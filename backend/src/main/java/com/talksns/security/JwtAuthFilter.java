package com.talksns.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.talksns.common.ErrorCode;
import com.talksns.common.Result;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String BLACKLIST_PREFIX = "auth:blacklist:";
    public static final String USER_ID_ATTR = "userId";

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh",
            "/api/v1/health"
    );

    private static final Set<String> PUBLIC_PATH_PREFIXES = Set.of(
            "/swagger-ui",
            "/v3/api-docs",
            "/actuator"
    );

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (PUBLIC_PATHS.contains(path)) {
            return true;
        }
        return PUBLIC_PATH_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            writeUnauthorized(response, "缺少认证令牌");
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());
        String tokenId;
        Long userId;

        try {
            tokenId = jwtUtil.getTokenId(token);
            userId = jwtUtil.getUserId(token);
        } catch (Exception e) {
            writeUnauthorized(response, "令牌无效或已过期");
            return;
        }

        // 检查黑名单
        String blacklistKey = BLACKLIST_PREFIX + tokenId;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey))) {
            writeUnauthorized(response, "令牌已失效");
            return;
        }

        request.setAttribute(USER_ID_ATTR, userId);
        chain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Result<Void> result = Result.fail(ErrorCode.UNAUTHORIZED, message);
        objectMapper.writeValue(response.getOutputStream(), result);
    }
}