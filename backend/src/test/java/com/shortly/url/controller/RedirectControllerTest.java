package com.shortly.url.controller;

import com.shortly.click.service.ClickLogService;
import com.shortly.url.entity.Url;
import com.shortly.url.mapper.UrlMapper;
import com.shortly.url.service.UrlCacheService;
import com.shortly.url.service.UrlCacheService.CachedUrl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RedirectController.class)
class RedirectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UrlMapper urlMapper;

    @MockitoBean
    private ClickLogService clickLogService;

    @MockitoBean
    private UrlCacheService urlCacheService;

    @MockitoBean
    private com.shortly.ratelimit.RateLimitService rateLimitService;

    @Test
    void 캐시_HIT_유효하면_302_DB조회_없음() throws Exception {
        CachedUrl cached = new CachedUrl("https://example.com/cached", LocalDateTime.now().plusDays(30));
        given(urlCacheService.get("aB3x7Kp")).willReturn(cached);

        Url url = Url.builder().id(1L).shortCode("aB3x7Kp").build();
        given(urlMapper.findByShortCode("aB3x7Kp")).willReturn(url);

        mockMvc.perform(get("/aB3x7Kp"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/cached"));

        verify(urlCacheService, never()).put(anyString(), anyString(), any());
    }

    @Test
    void 캐시_HIT_만료됨이면_캐시삭제_404() throws Exception {
        CachedUrl cached = new CachedUrl("https://example.com", LocalDateTime.now().minusDays(1));
        given(urlCacheService.get("eXpIr01")).willReturn(cached);

        mockMvc.perform(get("/eXpIr01"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("URL_NOT_FOUND"));

        verify(urlCacheService).evict("eXpIr01");
    }

    @Test
    void 캐시_MISS이면_DB조회후_캐시저장_302() throws Exception {
        given(urlCacheService.get("mIsS001")).willReturn(null);

        Url url = Url.builder()
                .id(1L)
                .shortCode("mIsS001")
                .originalUrl("https://example.com/db")
                .isActive(true)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .build();
        given(urlMapper.findByShortCode("mIsS001")).willReturn(url);

        mockMvc.perform(get("/mIsS001"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/db"));

        verify(urlCacheService).put(anyString(), anyString(), any());
        verify(clickLogService).logClick(anyLong(), anyString(), any(), any());
    }

    @Test
    void 캐시_MISS_DB에도_없으면_404() throws Exception {
        given(urlCacheService.get("nOnExSt")).willReturn(null);
        given(urlMapper.findByShortCode("nOnExSt")).willReturn(null);

        mockMvc.perform(get("/nOnExSt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("URL_NOT_FOUND"));
    }

    @Test
    void 캐시_MISS_만료된_URL이면_404() throws Exception {
        given(urlCacheService.get("eXpDb01")).willReturn(null);

        Url url = Url.builder()
                .id(1L)
                .shortCode("eXpDb01")
                .originalUrl("https://example.com")
                .isActive(true)
                .expiresAt(LocalDateTime.now().minusDays(1))
                .build();
        given(urlMapper.findByShortCode("eXpDb01")).willReturn(url);

        mockMvc.perform(get("/eXpDb01"))
                .andExpect(status().isNotFound());
    }
}
