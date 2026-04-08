package com.shortly.url.mapper;

import com.shortly.url.entity.Url;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class UrlMapperTest {

    @Autowired
    private UrlMapper urlMapper;

    private Url createUrl(String shortCode, String originalUrl, LocalDateTime expiresAt) {
        return Url.builder()
                .shortCode(shortCode)
                .originalUrl(originalUrl)
                .expiresAt(expiresAt)
                .build();
    }

    @Test
    void insert_정상_삽입() {
        Url url = createUrl("aB3x7Kp", "https://example.com", LocalDateTime.now().plusDays(90));

        urlMapper.insert(url);

        assertThat(url.getId()).isNotNull();
    }

    @Test
    void findByShortCode_활성_URL_조회() {
        Url url = createUrl("tEsT123", "https://example.com", LocalDateTime.now().plusDays(90));
        urlMapper.insert(url);

        Url found = urlMapper.findByShortCode("tEsT123");

        assertThat(found).isNotNull();
        assertThat(found.getOriginalUrl()).isEqualTo("https://example.com");
        assertThat(found.getIsActive()).isTrue();
        assertThat(found.getClickCount()).isEqualTo(0);
    }

    @Test
    void findByShortCode_비활성_URL은_조회되지_않는다() {
        Url url = createUrl("dEaD001", "https://example.com", LocalDateTime.now().plusDays(90));
        urlMapper.insert(url);
        urlMapper.deactivate("dEaD001");

        Url found = urlMapper.findByShortCode("dEaD001");

        assertThat(found).isNull();
    }

    @Test
    void findByOriginalUrlAndExpiresAt_중복_URL_조회() {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 7, 7, 0, 0, 0);
        Url url = createUrl("dUpL001", "https://duplicate.com", expiresAt);
        urlMapper.insert(url);

        Url found = urlMapper.findByOriginalUrlAndExpiresAt("https://duplicate.com", expiresAt);

        assertThat(found).isNotNull();
        assertThat(found.getShortCode()).isEqualTo("dUpL001");
    }

    @Test
    void findByOriginalUrlAndExpiresAt_만료일_다르면_조회되지_않는다() {
        LocalDateTime expiresAt1 = LocalDateTime.of(2026, 7, 7, 0, 0, 0);
        LocalDateTime expiresAt2 = LocalDateTime.of(2026, 8, 8, 0, 0, 0);
        urlMapper.insert(createUrl("dIfF001", "https://diff.com", expiresAt1));

        Url found = urlMapper.findByOriginalUrlAndExpiresAt("https://diff.com", expiresAt2);

        assertThat(found).isNull();
    }

    @Test
    void findAllActive_페이징_및_정렬() {
        for (int i = 0; i < 5; i++) {
            urlMapper.insert(createUrl("pAgE00" + i, "https://page" + i + ".com", LocalDateTime.now().plusDays(90)));
        }

        List<Url> page1 = urlMapper.findAllActive(0, 3, "createdAt", "desc");
        List<Url> page2 = urlMapper.findAllActive(3, 3, "createdAt", "desc");

        assertThat(page1).hasSize(3);
        assertThat(page2).hasSize(2);
    }

    @Test
    void countAllActive_활성_URL만_카운트() {
        urlMapper.insert(createUrl("cNt0001", "https://cnt1.com", LocalDateTime.now().plusDays(90)));
        urlMapper.insert(createUrl("cNt0002", "https://cnt2.com", LocalDateTime.now().plusDays(90)));
        urlMapper.insert(createUrl("cNt0003", "https://cnt3.com", LocalDateTime.now().plusDays(90)));
        urlMapper.deactivate("cNt0003");

        long count = urlMapper.countAllActive();

        assertThat(count).isGreaterThanOrEqualTo(2);
    }

    @Test
    void deactivate_활성_URL_비활성화() {
        urlMapper.insert(createUrl("dCtV001", "https://deactivate.com", LocalDateTime.now().plusDays(90)));

        int affected = urlMapper.deactivate("dCtV001");

        assertThat(affected).isEqualTo(1);
        assertThat(urlMapper.findByShortCode("dCtV001")).isNull();
    }

    @Test
    void deactivate_이미_비활성이면_0_반환() {
        urlMapper.insert(createUrl("dCtV002", "https://already.com", LocalDateTime.now().plusDays(90)));
        urlMapper.deactivate("dCtV002");

        int affected = urlMapper.deactivate("dCtV002");

        assertThat(affected).isEqualTo(0);
    }

    @Test
    void incrementClickCount_원자적_증가() {
        Url url = createUrl("cLiCk01", "https://click.com", LocalDateTime.now().plusDays(90));
        urlMapper.insert(url);

        for (int i = 0; i < 5; i++) {
            urlMapper.incrementClickCount(url.getId());
        }

        Url found = urlMapper.findByShortCode("cLiCk01");
        assertThat(found.getClickCount()).isEqualTo(5);
    }
}
