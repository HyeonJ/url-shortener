package com.shortly.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ShortlyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("shortly")
            .withUsername("shortly")
            .withPassword("shortly");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    private static String shortCode;

    @Test
    @Order(1)
    void URL_생성_201_shortCode_반환() throws Exception {
        String body = """
                {"originalUrl": "https://example.com/integration-test", "expiresInDays": 90}
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.shortCode").isNotEmpty())
                .andExpect(jsonPath("$.data.originalUrl").value("https://example.com/integration-test"))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        shortCode = json.get("data").get("shortCode").asText();
        assertThat(shortCode).matches("[a-zA-Z0-9]{7}");
    }

    @Test
    @Order(2)
    void 리다이렉트_302_Location_확인() throws Exception {
        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/integration-test"));
    }

    @Test
    @Order(3)
    void 다시_리다이렉트_click_count_2_확인() throws Exception {
        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isFound());

        // 비동기 클릭 로그 처리 대기
        Thread.sleep(500);

        mockMvc.perform(get("/api/v1/urls/" + shortCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clickCount").value(2));
    }

    @Test
    @Order(4)
    void 통계_조회_totalClicks_2_dailyClicks_배열_확인() throws Exception {
        mockMvc.perform(get("/api/v1/urls/" + shortCode + "/stats?days=7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shortCode").value(shortCode))
                .andExpect(jsonPath("$.data.totalClicks").value(2))
                .andExpect(jsonPath("$.data.dailyClicks").isArray())
                .andExpect(jsonPath("$.data.dailyClicks.length()").value(7));
    }

    @Test
    @Order(5)
    void URL_비활성화_200() throws Exception {
        mockMvc.perform(delete("/api/v1/urls/" + shortCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("URL이 비활성화되었습니다."));
    }

    @Test
    @Order(6)
    void 비활성화된_URL_리다이렉트_404() throws Exception {
        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("URL_NOT_FOUND"));
    }

    @Test
    @Order(7)
    void Rate_Limit_초과_시_429() throws Exception {
        // 이전 테스트에서 이미 POST 요청이 발생했으므로 남은 횟수만큼 채움
        for (int i = 0; i < 20; i++) {
            String body = String.format(
                    "{\"originalUrl\": \"https://ratelimit-test.com/page%d\", \"expiresInDays\": 30}", i);
            mockMvc.perform(post("/api/v1/urls")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body));
        }

        // 확실히 초과된 상태에서 추가 요청 → 429
        String body = "{\"originalUrl\": \"https://ratelimit-test.com/blocked\", \"expiresInDays\": 30}";
        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("RATE_LIMIT_EXCEEDED"));
    }
}
