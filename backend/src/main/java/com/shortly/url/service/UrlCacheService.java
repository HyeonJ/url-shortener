package com.shortly.url.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX = "url:";
    private static final Duration TTL = Duration.ofHours(24);

    public CachedUrl get(String shortCode) {
        String json = redisTemplate.opsForValue().get(KEY_PREFIX + shortCode);
        if (json == null) {
            return null;
        }
        try {
            Map<String, String> map = objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
            return new CachedUrl(map.get("originalUrl"), LocalDateTime.parse(map.get("expiresAt")));
        } catch (JsonProcessingException e) {
            log.error("[UrlCacheService.get] JSON 파싱 실패 shortCode={}", shortCode, e);
            evict(shortCode);
            return null;
        }
    }

    public void put(String shortCode, String originalUrl, LocalDateTime expiresAt) {
        try {
            Map<String, String> map = Map.of(
                    "originalUrl", originalUrl,
                    "expiresAt", expiresAt.toString()
            );
            String json = objectMapper.writeValueAsString(map);
            redisTemplate.opsForValue().set(KEY_PREFIX + shortCode, json, TTL);
        } catch (JsonProcessingException e) {
            log.error("[UrlCacheService.put] JSON 직렬화 실패 shortCode={}", shortCode, e);
        }
    }

    public void evict(String shortCode) {
        redisTemplate.delete(KEY_PREFIX + shortCode);
    }

    public record CachedUrl(String originalUrl, LocalDateTime expiresAt) {}
}
