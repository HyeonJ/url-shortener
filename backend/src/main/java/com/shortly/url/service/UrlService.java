package com.shortly.url.service;

import com.shortly.click.dto.DailyClick;
import com.shortly.click.mapper.ClickLogMapper;
import com.shortly.common.dto.PageResponse;
import com.shortly.common.exception.BusinessException;
import com.shortly.common.exception.ErrorCode;
import com.shortly.common.util.ShortCodeGenerator;
import com.shortly.url.dto.UrlCreateRequest;
import com.shortly.url.dto.UrlResponse;
import com.shortly.url.dto.UrlStatsResponse;
import com.shortly.url.entity.Url;
import com.shortly.url.mapper.UrlBlacklistMapper;
import com.shortly.url.mapper.UrlMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlService {

    private final UrlMapper urlMapper;
    private final UrlBlacklistMapper urlBlacklistMapper;
    private final ClickLogMapper clickLogMapper;
    private final ShortCodeGenerator shortCodeGenerator;
    private final UrlCacheService urlCacheService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    private static final int DEFAULT_EXPIRES_IN_DAYS = 90;
    private static final int MAX_EXPIRES_IN_DAYS = 365;
    private static final int MAX_URL_LENGTH = 2048;
    private static final int MAX_RETRY_COUNT = 3;
    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of("createdAt", "clickCount", "expiresAt");
    private static final Set<String> ALLOWED_SORT_DIRECTIONS = Set.of("asc", "desc");

    @Transactional
    public UrlResponse createUrl(UrlCreateRequest request) {
        log.info("[createUrl] originalUrl={}", request.getOriginalUrl());

        validateOriginalUrl(request.getOriginalUrl());
        int expiresInDays = validateAndGetExpiresInDays(request.getExpiresInDays());
        checkBlacklist(request.getOriginalUrl());

        LocalDateTime expiresAt = LocalDateTime.now().plusDays(expiresInDays).toLocalDate().atStartOfDay();

        Url existing = urlMapper.findByOriginalUrlAndExpiresAt(request.getOriginalUrl(), expiresAt);
        if (existing != null) {
            log.info("[createUrl] 기존 URL 반환 shortCode={}", existing.getShortCode());
            return UrlResponse.createFrom(existing, baseUrl);
        }

        Url url = insertWithRetry(request.getOriginalUrl(), expiresAt);
        log.info("[createUrl] 완료 shortCode={}", url.getShortCode());
        return UrlResponse.createFrom(url, baseUrl);
    }

    @Transactional(readOnly = true)
    public UrlResponse getUrl(String shortCode) {
        log.info("[getUrl] shortCode={}", shortCode);
        Url url = urlMapper.findByShortCode(shortCode);
        if (url == null) {
            throw new BusinessException(ErrorCode.URL_NOT_FOUND);
        }
        return UrlResponse.from(url, baseUrl);
    }

    @Transactional(readOnly = true)
    public PageResponse<UrlResponse> getUrls(int page, int size, String sort) {
        log.info("[getUrls] page={}, size={}, sort={}", page, size, sort);

        String[] sortParts = parseSortParameter(sort);
        String sortColumn = sortParts[0];
        String sortDirection = sortParts[1];

        int offset = page * size;
        List<Url> urls = urlMapper.findAllActive(offset, size, sortColumn, sortDirection);
        long totalElements = urlMapper.countAllActive();

        List<UrlResponse> content = urls.stream()
                .map(url -> UrlResponse.from(url, baseUrl))
                .toList();

        return PageResponse.of(content, page, size, totalElements);
    }

    @Transactional
    public void deactivateUrl(String shortCode) {
        log.info("[deactivateUrl] shortCode={}", shortCode);
        int affected = urlMapper.deactivate(shortCode);
        if (affected == 0) {
            throw new BusinessException(ErrorCode.URL_NOT_FOUND);
        }
        urlCacheService.evict(shortCode);
        log.info("[deactivateUrl] 완료 shortCode={}", shortCode);
    }

    @Transactional(readOnly = true)
    public UrlStatsResponse getStats(String shortCode, int days) {
        log.info("[getStats] shortCode={}, days={}", shortCode, days);

        Url url = urlMapper.findByShortCode(shortCode);
        if (url == null) {
            throw new BusinessException(ErrorCode.URL_NOT_FOUND);
        }

        List<DailyClick> rawClicks = clickLogMapper.findDailyClicksByUrlId(url.getId(), days);
        List<DailyClick> filledClicks = fillMissingDates(rawClicks, days);

        return UrlStatsResponse.builder()
                .shortCode(shortCode)
                .totalClicks(url.getClickCount())
                .dailyClicks(filledClicks)
                .build();
    }

    private List<DailyClick> fillMissingDates(List<DailyClick> rawClicks, int days) {
        Map<LocalDate, Long> clickMap = rawClicks.stream()
                .collect(Collectors.toMap(DailyClick::getDate, DailyClick::getCount));

        List<DailyClick> filled = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i < days; i++) {
            LocalDate date = today.minusDays(i);
            filled.add(new DailyClick(date, clickMap.getOrDefault(date, 0L)));
        }
        return filled;
    }

    private void validateOriginalUrl(String originalUrl) {
        if (originalUrl == null || originalUrl.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_URL);
        }
        if (originalUrl.length() > MAX_URL_LENGTH) {
            throw new BusinessException(ErrorCode.URL_TOO_LONG);
        }
        if (!originalUrl.startsWith("http://") && !originalUrl.startsWith("https://")) {
            throw new BusinessException(ErrorCode.INVALID_URL);
        }
        try {
            new URI(originalUrl).toURL();
        } catch (URISyntaxException | MalformedURLException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_URL);
        }
    }

    private int validateAndGetExpiresInDays(Integer expiresInDays) {
        if (expiresInDays == null) {
            return DEFAULT_EXPIRES_IN_DAYS;
        }
        if (expiresInDays < 1 || expiresInDays > MAX_EXPIRES_IN_DAYS) {
            throw new BusinessException(ErrorCode.INVALID_EXPIRY);
        }
        return expiresInDays;
    }

    private void checkBlacklist(String originalUrl) {
        try {
            String host = new URI(originalUrl).getHost();
            if (host != null && urlBlacklistMapper.existsByDomain(host)) {
                throw new BusinessException(ErrorCode.BLACKLISTED_URL);
            }
        } catch (URISyntaxException e) {
            throw new BusinessException(ErrorCode.INVALID_URL);
        }
    }

    private Url insertWithRetry(String originalUrl, LocalDateTime expiresAt) {
        for (int attempt = 0; attempt < MAX_RETRY_COUNT; attempt++) {
            try {
                String shortCode = shortCodeGenerator.generate();
                Url url = Url.builder()
                        .shortCode(shortCode)
                        .originalUrl(originalUrl)
                        .expiresAt(expiresAt)
                        .build();
                urlMapper.insert(url);
                return url;
            } catch (DataIntegrityViolationException e) {
                log.warn("[insertWithRetry] shortCode 충돌, 재시도 attempt={}", attempt + 1);
            }
        }
        throw new BusinessException(ErrorCode.INTERNAL_ERROR);
    }

    private String[] parseSortParameter(String sort) {
        if (sort == null || sort.isBlank()) {
            return new String[]{"createdAt", "desc"};
        }
        String[] parts = sort.split(",");
        String column = parts.length > 0 ? parts[0].trim() : "createdAt";
        String direction = parts.length > 1 ? parts[1].trim().toLowerCase() : "desc";

        if (!ALLOWED_SORT_COLUMNS.contains(column)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER);
        }
        if (!ALLOWED_SORT_DIRECTIONS.contains(direction)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER);
        }
        return new String[]{column, direction};
    }
}
