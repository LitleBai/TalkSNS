package com.talksns.service;

import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * 接口限流 — Redis 滑动窗口（ZSET）
 * 按 IP + action 维度限流，窗口内超过阈值则拒绝
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;

    private static final String KEY_PREFIX = "ratelimit:";
    /** 每个窗口内最大请求数 */
    private static final long MAX_REQUESTS = 10;
    /** 窗口时长 */
    private static final Duration WINDOW = Duration.ofMinutes(1);

    /**
     * 检查是否允许请求，超限抛出 BusinessException(TOO_MANY_REQUESTS)
     * @param ip     客户端 IP
     * @param action 操作标识（如 login、register）
     */
    public void checkOrThrow(String ip, String action) {
        String key = KEY_PREFIX + action + ":" + ip;
        long now = Instant.now().toEpochMilli();
        long windowStart = now - WINDOW.toMillis();

        // 移除窗口外的旧记录
        redisTemplate.opsForZSet().removeRangeByScore(key, 0, windowStart);

        // 统计窗口内请求数
        Long count = redisTemplate.opsForZSet().zCard(key);
        if (count != null && count >= MAX_REQUESTS) {
            log.warn("限流触发 action={} ip={} count={}", action, ip, count);
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "请求过于频繁，请稍后再试");
        }

        // 记录本次请求
        redisTemplate.opsForZSet().add(key, String.valueOf(now), now);
        // 设置 key 过期时间略大于窗口，避免无用 key 堆积
        redisTemplate.expire(key, WINDOW.plusSeconds(10));
    }
}