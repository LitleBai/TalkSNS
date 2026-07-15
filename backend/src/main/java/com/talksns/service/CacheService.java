package com.talksns.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存服务 — 缓存动态数据（帖子、评论）、用户信息
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    // ── TTL（秒） ──
    public static final long TTL_POST_DETAIL = 600;  // 帖子详情 10 分钟
    public static final long TTL_POST_LIST = 300;    // 帖子列表 5 分钟
    public static final long TTL_COMMENT = 180;      // 评论列表 3 分钟
    public static final long TTL_USER = 1800;        // 用户信息 30 分钟

    // ── Redis Key 前缀 ──
    public static final String KEY_POST_DETAIL = "post:detail:";
    public static final String KEY_POST_TIMELINE = "post:timeline:";
    public static final String KEY_POST_USER = "post:user:";
    public static final String KEY_COMMENT_POST = "comment:post:";
    public static final String KEY_COMMENT_REPLY = "comment:reply:";
    public static final String KEY_USER = "user:";

    /** 从缓存读取 JSON 并反序列化为目标类型 */
    public <T> Optional<T> get(String key, Class<T> type) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json == null) return Optional.empty();
            return Optional.of(objectMapper.readValue(json, type));
        } catch (JsonProcessingException e) {
            log.warn("缓存反序列化失败 key={}", key, e);
            return Optional.empty();
        }
    }

    /** 从缓存读取 JSON 并反序列化为目标类型（支持泛型，如 PageResult<PostVO>） */
    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(String key, JavaType javaType) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json == null) return Optional.empty();
            return Optional.of((T) objectMapper.readValue(json, javaType));
        } catch (JsonProcessingException e) {
            log.warn("缓存反序列化失败 key={}", key, e);
            return Optional.empty();
        }
    }

    /** 将对象序列化为 JSON 写入缓存，设置 TTL */
    public void set(String key, Object value, long ttlSeconds) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, json, ttlSeconds, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            log.warn("缓存序列化失败 key={}", key, e);
        }
    }

    /** 删除单条缓存 */
    public void delete(String key) {
        redisTemplate.delete(key);
    }

    /** 按模式批量删除缓存（如 post:timeline:*） */
    public void deleteByPattern(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    /** 检查缓存是否存在 */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}