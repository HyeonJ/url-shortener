package com.shortly.url.controller;

import com.shortly.common.dto.ApiResponse;
import com.shortly.common.dto.PageResponse;
import com.shortly.common.exception.BusinessException;
import com.shortly.common.exception.ErrorCode;
import com.shortly.url.dto.UrlCreateRequest;
import com.shortly.url.dto.UrlResponse;
import com.shortly.url.dto.UrlStatsResponse;
import com.shortly.url.service.UrlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/urls")
@RequiredArgsConstructor
public class UrlController {

    private final UrlService urlService;

    @PostMapping
    public ResponseEntity<ApiResponse<UrlResponse>> createUrl(@RequestBody UrlCreateRequest request) {
        log.info("[POST /api/v1/urls] originalUrl={}", request.getOriginalUrl());
        UrlResponse response = urlService.createUrl(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<UrlResponse>>> getUrls(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        log.info("[GET /api/v1/urls] page={}, size={}, sort={}", page, size, sort);

        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER);
        }

        PageResponse<UrlResponse> response = urlService.getUrls(page, size, sort);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{shortCode}")
    public ResponseEntity<ApiResponse<UrlResponse>> getUrl(@PathVariable String shortCode) {
        log.info("[GET /api/v1/urls/{}]", shortCode);
        UrlResponse response = urlService.getUrl(shortCode);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @DeleteMapping("/{shortCode}")
    public ResponseEntity<ApiResponse<Void>> deactivateUrl(@PathVariable String shortCode) {
        log.info("[DELETE /api/v1/urls/{}]", shortCode);
        urlService.deactivateUrl(shortCode);
        return ResponseEntity.ok(ApiResponse.success(null, "URL이 비활성화되었습니다."));
    }

    @GetMapping("/{shortCode}/stats")
    public ResponseEntity<ApiResponse<UrlStatsResponse>> getStats(
            @PathVariable String shortCode,
            @RequestParam(defaultValue = "30") int days) {
        log.info("[GET /api/v1/urls/{}/stats] days={}", shortCode, days);

        if (days < 1 || days > 90) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER);
        }

        UrlStatsResponse response = urlService.getStats(shortCode, days);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
