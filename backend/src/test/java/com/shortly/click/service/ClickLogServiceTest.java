package com.shortly.click.service;

import com.shortly.click.entity.ClickLog;
import com.shortly.click.mapper.ClickLogMapper;
import com.shortly.url.mapper.UrlMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ClickLogServiceTest {

    @InjectMocks
    private ClickLogService clickLogService;

    @Mock
    private ClickLogMapper clickLogMapper;

    @Mock
    private UrlMapper urlMapper;

    @Test
    void logClick_클릭로그_삽입_및_카운트_증가() {
        clickLogService.logClick(1L, "127.0.0.1", "https://google.com", "Mozilla/5.0");

        verify(clickLogMapper).insert(any(ClickLog.class));
        verify(urlMapper).incrementClickCount(eq(1L));
    }
}
