package com.shortly.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final StringRedisTemplate redisTemplate;

    private static final String KEY_PREFIX = "rate:";
    private static final int MAX_REQUESTS = 10;
    private static final Duration WINDOW = Duration.ofSeconds(60);

    public boolean isAllowed(String clientIp) {
        String key = KEY_PREFIX + clientIp;
        Long count = redisTemplate.opsForValue().increment(key);

        if (count != null && count == 1) {
            redisTemplate.expire(key, WINDOW);
        }

        boolean allowed = count != null && count <= MAX_REQUESTS;
        if (!allowed) {
            log.warn("[RateLimit] IP={} 제한 초과 count={}", clientIp, count);
        }
        return allowed;
    }
}
