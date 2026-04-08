package com.shortly.click.service;

import com.shortly.click.entity.ClickLog;
import com.shortly.click.mapper.ClickLogMapper;
import com.shortly.url.mapper.UrlMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClickLogService {

    private final ClickLogMapper clickLogMapper;
    private final UrlMapper urlMapper;

    @Async
    @Transactional
    public void logClick(Long urlId, String ipAddress, String referer, String userAgent) {
        log.info("[logClick] urlId={}, ip={}", urlId, ipAddress);

        ClickLog clickLog = ClickLog.builder()
                .urlId(urlId)
                .ipAddress(ipAddress)
                .referer(referer)
                .userAgent(userAgent)
                .build();
        clickLogMapper.insert(clickLog);

        urlMapper.incrementClickCount(urlId);
        log.info("[logClick] 완료 urlId={}", urlId);
    }
}
