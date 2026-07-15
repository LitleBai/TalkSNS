package com.talksns.controller;

import com.talksns.common.Result;
import com.talksns.dto.LoginRequest;
import com.talksns.dto.RefreshRequest;
import com.talksns.dto.RegisterRequest;
import com.talksns.security.JwtUtil;
import com.talksns.security.JwtAuthFilter;
import com.talksns.service.RateLimiterService;
import com.talksns.service.UserService;
import com.talksns.vo.AuthResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "认证", description = "用户注册、登录、退出、刷新 Token")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final RateLimiterService rateLimiterService;

    /** 提取客户端 IP */
    private static String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                         HttpServletRequest httpRequest) {
        rateLimiterService.checkOrThrow(getClientIp(httpRequest), "register");
        AuthResponse response = userService.register(request);
        return Result.success(response);
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                       HttpServletRequest httpRequest) {
        rateLimiterService.checkOrThrow(getClientIp(httpRequest), "login");
        AuthResponse response = userService.login(request);
        return Result.success(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    public Result<Void> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            String tokenId = jwtUtil.getTokenId(token);
            userService.logout(token, tokenId);
        }
        return Result.success();
    }

    @PostMapping("/refresh")
    @Operation(summary = "刷新 Access Token（Refresh Token 轮换）")
    public Result<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        AuthResponse response = userService.refreshToken(request.getRefreshToken());
        return Result.success(response);
    }
}