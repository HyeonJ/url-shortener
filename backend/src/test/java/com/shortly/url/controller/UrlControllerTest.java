package com.shortly.url.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortly.common.dto.PageResponse;
import com.shortly.common.exception.BusinessException;
import com.shortly.common.exception.ErrorCode;
import com.shortly.click.dto.DailyClick;
import com.shortly.url.dto.UrlCreateRequest;
import com.shortly.url.dto.UrlResponse;
import com.shortly.url.dto.UrlStatsResponse;
import com.shortly.url.service.UrlService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UrlController.class)
class UrlControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UrlService urlService;

    @MockitoBean
    private com.shortly.ratelimit.RateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        given(rateLimitService.isAllowed(anyString())).willReturn(true);
    }

    @Test
    void POST_URL_생성_성공_201() throws Exception {
        UrlCreateRequest request = new UrlCreateRequest("https://example.com/long", 90);
        UrlResponse response = UrlResponse.builder()
                .shortCode("aB3x7Kp")
                .shortUrl("http://localhost:8080/aB3x7Kp")
                .originalUrl("https://example.com/long")
                .expiresAt(LocalDateTime.now().plusDays(90))
                .createdAt(LocalDateTime.now())
                .build();

        given(urlService.createUrl(any())).willReturn(response);

        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.shortCode").value("aB3x7Kp"))
                .andExpect(jsonPath("$.data.shortUrl").value("http://localhost:8080/aB3x7Kp"));
    }

    @Test
    void POST_잘못된_URL이면_400() throws Exception {
        UrlCreateRequest request = new UrlCreateRequest("not-a-url", null);

        given(urlService.createUrl(any())).willThrow(new BusinessException(ErrorCode.INVALID_URL));

        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("INVALID_URL"));
    }

    @Test
    void GET_URL_목록_조회_200() throws Exception {
        UrlResponse urlResponse = UrlResponse.builder()
                .shortCode("aB3x7Kp")
                .shortUrl("http://localhost:8080/aB3x7Kp")
                .originalUrl("https://example.com")
                .clickCount(10L)
                .isActive(true)
                .expiresAt(LocalDateTime.now().plusDays(90))
                .createdAt(LocalDateTime.now())
                .build();
        PageResponse<UrlResponse> pageResponse = PageResponse.of(List.of(urlResponse), 0, 20, 1);

        given(urlService.getUrls(anyInt(), anyInt(), anyString())).willReturn(pageResponse);

        mockMvc.perform(get("/api/v1/urls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].shortCode").value("aB3x7Kp"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void GET_URL_상세_조회_200() throws Exception {
        UrlResponse response = UrlResponse.builder()
                .shortCode("aB3x7Kp")
                .shortUrl("http://localhost:8080/aB3x7Kp")
                .originalUrl("https://example.com")
                .clickCount(42L)
                .isActive(true)
                .expiresAt(LocalDateTime.now().plusDays(90))
                .createdAt(LocalDateTime.now())
                .build();

        given(urlService.getUrl("aB3x7Kp")).willReturn(response);

        mockMvc.perform(get("/api/v1/urls/aB3x7Kp"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.shortCode").value("aB3x7Kp"))
                .andExpect(jsonPath("$.data.clickCount").value(42));
    }

    @Test
    void GET_존재하지_않는_shortCode이면_404() throws Exception {
        given(urlService.getUrl("nOnExSt")).willThrow(new BusinessException(ErrorCode.URL_NOT_FOUND));

        mockMvc.perform(get("/api/v1/urls/nOnExSt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("URL_NOT_FOUND"));
    }

    @Test
    void DELETE_URL_비활성화_200() throws Exception {
        mockMvc.perform(delete("/api/v1/urls/aB3x7Kp"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("URL이 비활성화되었습니다."));
    }

    @Test
    void DELETE_존재하지_않는_shortCode이면_404() throws Exception {
        doThrow(new BusinessException(ErrorCode.URL_NOT_FOUND)).when(urlService).deactivateUrl("nOnExSt");

        mockMvc.perform(delete("/api/v1/urls/nOnExSt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("URL_NOT_FOUND"));
    }

    @Test
    void GET_잘못된_페이징_파라미터이면_400() throws Exception {
        mockMvc.perform(get("/api/v1/urls").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));
    }

    @Test
    void GET_클릭_통계_조회_200() throws Exception {
        UrlStatsResponse statsResponse = UrlStatsResponse.builder()
                .shortCode("aB3x7Kp")
                .totalClicks(42)
                .dailyClicks(List.of(
                        new DailyClick(LocalDate.of(2026, 4, 8), 23),
                        new DailyClick(LocalDate.of(2026, 4, 7), 19)
                ))
                .build();

        given(urlService.getStats("aB3x7Kp", 30)).willReturn(statsResponse);

        mockMvc.perform(get("/api/v1/urls/aB3x7Kp/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.shortCode").value("aB3x7Kp"))
                .andExpect(jsonPath("$.data.totalClicks").value(42))
                .andExpect(jsonPath("$.data.dailyClicks[0].count").value(23));
    }

    @Test
    void GET_통계_days_범위_초과이면_400() throws Exception {
        mockMvc.perform(get("/api/v1/urls/aB3x7Kp/stats").param("days", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));
    }

    @Test
    void GET_통계_존재하지_않는_URL이면_404() throws Exception {
        given(urlService.getStats("nOnExSt", 30)).willThrow(new BusinessException(ErrorCode.URL_NOT_FOUND));

        mockMvc.perform(get("/api/v1/urls/nOnExSt/stats"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("URL_NOT_FOUND"));
    }
}
