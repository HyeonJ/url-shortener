package com.shortly.url.service;

import com.shortly.click.mapper.ClickLogMapper;
import com.shortly.common.exception.BusinessException;
import com.shortly.common.exception.ErrorCode;
import com.shortly.common.util.ShortCodeGenerator;
import com.shortly.url.dto.UrlCreateRequest;
import com.shortly.url.dto.UrlResponse;
import com.shortly.url.entity.Url;
import com.shortly.url.mapper.UrlBlacklistMapper;
import com.shortly.url.mapper.UrlMapper;
import com.shortly.url.service.UrlCacheService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @InjectMocks
    private UrlService urlService;

    @Mock
    private UrlMapper urlMapper;

    @Mock
    private UrlBlacklistMapper urlBlacklistMapper;

    @Mock
    private ClickLogMapper clickLogMapper;

    @Mock
    private ShortCodeGenerator shortCodeGenerator;

    @Mock
    private UrlCacheService urlCacheService;

    private void setBaseUrl() {
        ReflectionTestUtils.setField(urlService, "baseUrl", "http://localhost:8080");
    }

    @Test
    void createUrl_정상_생성() {
        setBaseUrl();
        UrlCreateRequest request = new UrlCreateRequest("https://example.com/long/path", 90);

        given(urlBlacklistMapper.existsByDomain("example.com")).willReturn(false);
        given(urlMapper.findByOriginalUrlAndExpiresAt(anyString(), any())).willReturn(null);
        given(shortCodeGenerator.generate()).willReturn("aB3x7Kp");
        doAnswer(invocation -> {
            Url url = invocation.getArgument(0);
            ReflectionTestUtils.setField(url, "id", 1L);
            ReflectionTestUtils.setField(url, "createdAt", LocalDateTime.now());
            return null;
        }).when(urlMapper).insert(any(Url.class));

        UrlResponse response = urlService.createUrl(request);

        assertThat(response.getShortCode()).isEqualTo("aB3x7Kp");
        assertThat(response.getOriginalUrl()).isEqualTo("https://example.com/long/path");
    }

    @Test
    void createUrl_동일_URL과_만료일이면_기존_코드_반환() {
        setBaseUrl();
        UrlCreateRequest request = new UrlCreateRequest("https://example.com", 90);
        Url existing = Url.builder()
                .id(1L)
                .shortCode("eXiSt01")
                .originalUrl("https://example.com")
                .expiresAt(LocalDateTime.now().plusDays(90))
                .createdAt(LocalDateTime.now())
                .build();

        given(urlBlacklistMapper.existsByDomain("example.com")).willReturn(false);
        given(urlMapper.findByOriginalUrlAndExpiresAt(anyString(), any())).willReturn(existing);

        UrlResponse response = urlService.createUrl(request);

        assertThat(response.getShortCode()).isEqualTo("eXiSt01");
        verify(urlMapper, times(0)).insert(any());
    }

    @Test
    void createUrl_동일_URL이지만_다른_만료일이면_새_코드_생성() {
        setBaseUrl();
        UrlCreateRequest request = new UrlCreateRequest("https://example.com", 30);

        given(urlBlacklistMapper.existsByDomain("example.com")).willReturn(false);
        given(urlMapper.findByOriginalUrlAndExpiresAt(anyString(), any())).willReturn(null);
        given(shortCodeGenerator.generate()).willReturn("nEw0001");

        UrlResponse response = urlService.createUrl(request);

        assertThat(response.getShortCode()).isEqualTo("nEw0001");
        verify(urlMapper).insert(any());
    }

    @Test
    void createUrl_shortCode_충돌_시_재시도_후_성공() {
        setBaseUrl();
        UrlCreateRequest request = new UrlCreateRequest("https://example.com", 90);

        given(urlBlacklistMapper.existsByDomain("example.com")).willReturn(false);
        given(urlMapper.findByOriginalUrlAndExpiresAt(anyString(), any())).willReturn(null);
        given(shortCodeGenerator.generate()).willReturn("cOlL001", "cOlL002", "sUcC003");
        doAnswer(invocation -> { throw new DataIntegrityViolationException("duplicate"); })
                .doAnswer(invocation -> { throw new DataIntegrityViolationException("duplicate"); })
                .doAnswer(invocation -> {
                    Url url = invocation.getArgument(0);
                    ReflectionTestUtils.setField(url, "id", 1L);
                    ReflectionTestUtils.setField(url, "createdAt", LocalDateTime.now());
                    return null;
                })
                .when(urlMapper).insert(any(Url.class));

        UrlResponse response = urlService.createUrl(request);

        assertThat(response.getShortCode()).isEqualTo("sUcC003");
        verify(urlMapper, times(3)).insert(any());
    }

    @Test
    void createUrl_잘못된_URL_형식이면_예외() {
        setBaseUrl();
        UrlCreateRequest request = new UrlCreateRequest("not-a-url", null);

        assertThatThrownBy(() -> urlService.createUrl(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_URL));
    }

    @Test
    void createUrl_블랙리스트_도메인이면_예외() {
        setBaseUrl();
        UrlCreateRequest request = new UrlCreateRequest("https://malicious.com/path", 90);

        given(urlBlacklistMapper.existsByDomain("malicious.com")).willReturn(true);

        assertThatThrownBy(() -> urlService.createUrl(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.BLACKLISTED_URL));
    }

    @Test
    void createUrl_만료일_범위_초과이면_예외() {
        setBaseUrl();
        UrlCreateRequest request = new UrlCreateRequest("https://example.com", 400);

        assertThatThrownBy(() -> urlService.createUrl(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_EXPIRY));
    }

    @Test
    void getUrl_존재하지_않는_shortCode이면_예외() {
        setBaseUrl();
        given(urlMapper.findByShortCode("nOnExSt")).willReturn(null);

        assertThatThrownBy(() -> urlService.getUrl("nOnExSt"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.URL_NOT_FOUND));
    }

    @Test
    void deactivateUrl_존재하지_않는_shortCode이면_예외() {
        setBaseUrl();
        given(urlMapper.deactivate("nOnExSt")).willReturn(0);

        assertThatThrownBy(() -> urlService.deactivateUrl("nOnExSt"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.URL_NOT_FOUND));
    }
}
