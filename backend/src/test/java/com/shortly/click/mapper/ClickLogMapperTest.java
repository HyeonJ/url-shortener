package com.shortly.click.mapper;

import com.shortly.click.dto.DailyClick;
import com.shortly.click.entity.ClickLog;
import com.shortly.url.entity.Url;
import com.shortly.url.mapper.UrlMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class ClickLogMapperTest {

    @Autowired
    private ClickLogMapper clickLogMapper;

    @Autowired
    private UrlMapper urlMapper;

    private Long urlId;

    @BeforeEach
    void setUp() {
        Url url = Url.builder()
                .shortCode("cLkT001")
                .originalUrl("https://click-test.com")
                .expiresAt(LocalDateTime.now().plusDays(90))
                .build();
        urlMapper.insert(url);
        urlId = url.getId();
    }

    @Test
    void insert_클릭_로그_저장() {
        ClickLog clickLog = ClickLog.builder()
                .urlId(urlId)
                .ipAddress("127.0.0.1")
                .referer("https://google.com")
                .userAgent("Mozilla/5.0")
                .build();

        clickLogMapper.insert(clickLog);

        assertThat(clickLog.getId()).isNotNull();
    }

    @Test
    void findDailyClicksByUrlId_일별_집계() {
        for (int i = 0; i < 5; i++) {
            clickLogMapper.insert(ClickLog.builder()
                    .urlId(urlId)
                    .ipAddress("127.0.0.1")
                    .build());
        }

        List<DailyClick> dailyClicks = clickLogMapper.findDailyClicksByUrlId(urlId, 30);

        assertThat(dailyClicks).hasSize(1);
        assertThat(dailyClicks.get(0).getCount()).isEqualTo(5);
    }

    @Test
    void findDailyClicksByUrlId_클릭_없으면_빈_리스트() {
        List<DailyClick> dailyClicks = clickLogMapper.findDailyClicksByUrlId(urlId, 30);

        assertThat(dailyClicks).isEmpty();
    }
}
