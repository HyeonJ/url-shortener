package com.shortly.url.controller;

import com.shortly.click.service.ClickLogService;
import com.shortly.common.exception.BusinessException;
import com.shortly.common.exception.ErrorCode;
import com.shortly.url.entity.Url;
import com.shortly.url.mapper.UrlMapper;
import com.shortly.url.service.UrlCacheService;
import com.shortly.url.service.UrlCacheService.CachedUrl;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@Slf4j
@RestController
@RequiredArgsConstructor
public class RedirectController {

    private final UrlMapper urlMapper;
    private final ClickLogService clickLogService;
    private final UrlCacheService urlCacheService;

    @GetMapping("/{shortCode:[a-zA-Z0-9]{7}}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode, HttpServletRequest request) {
        log.info("[GET /{}] redirect", shortCode);

        CachedUrl cached = urlCacheService.get(shortCode);
        if (cached != null) {
            if (cached.expiresAt().isBefore(LocalDateTime.now())) {
                log.info("[GET /{}] 캐시 HIT but 만료됨", shortCode);
                urlCacheService.evict(shortCode);
                throw new BusinessException(ErrorCode.URL_NOT_FOUND);
            }
            log.info("[GET /{}] 캐시 HIT", shortCode);
            logClickFromDb(shortCode, request);
            return redirectTo(cached.originalUrl());
        }

        log.info("[GET /{}] 캐시 MISS → DB 조회", shortCode);
        Url url = urlMapper.findByShortCode(shortCode);

        if (url == null || !url.getIsActive() || url.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.URL_NOT_FOUND);
        }

        urlCacheService.put(shortCode, url.getOriginalUrl(), url.getExpiresAt());

        clickLogService.logClick(
                url.getId(),
                request.getRemoteAddr(),
                request.getHeader("Referer"),
                request.getHeader("User-Agent")
        );

        return redirectTo(url.getOriginalUrl());
    }

    private void logClickFromDb(String shortCode, HttpServletRequest request) {
        Url url = urlMapper.findByShortCode(shortCode);
        if (url != null) {
            clickLogService.logClick(
                    url.getId(),
                    request.getRemoteAddr(),
                    request.getHeader("Referer"),
                    request.getHeader("User-Agent")
            );
        }
    }

    private ResponseEntity<Void> redirectTo(String originalUrl) {
        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(java.net.URI.create(originalUrl));
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }
}
