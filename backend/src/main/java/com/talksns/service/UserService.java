package com.talksns.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.common.PageResult;
import com.talksns.dto.LoginRequest;
import com.talksns.dto.RegisterRequest;
import com.talksns.dto.UpdateUserRequest;
import com.talksns.entity.User;
import com.talksns.mapper.UserMapper;
import com.talksns.security.JwtUtil;
import com.talksns.vo.AuthResponse;
import com.talksns.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String REFRESH_TOKEN_PREFIX = "auth:refresh:";
    private static final String BLACKLIST_PREFIX = "auth:blacklist:";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final CacheService cacheService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // 检查用户名唯一
        if (userMapper.exists(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()))) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已被注册");
        }

        // 检查邮箱唯一
        if (userMapper.exists(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, request.getEmail()))) {
            throw new BusinessException(ErrorCode.CONFLICT, "邮箱已被注册");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getUsername()); // 默认昵称 = 用户名
        user.setStatus(1);

        userMapper.insert(user);

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        // 按用户名或邮箱查找
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getAccount())
                .or()
                .eq(User::getEmail, request.getAccount()));

        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }

        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "账号已被禁用");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }

        return buildAuthResponse(user);
    }

    public void logout(String token, String tokenId) {
        // 将 access token 加入黑名单
        long remaining = jwtUtil.getRemainingSeconds(token);
        if (remaining > 0) {
            redisTemplate.opsForValue().set(
                    BLACKLIST_PREFIX + tokenId, "1", remaining, TimeUnit.SECONDS);
        }

        // 删除 refresh token
        Long userId = jwtUtil.getUserId(token);
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);
    }

    /** 刷新 Access Token — 校验 Refresh Token 与 Redis 中一致后签发新的 Access Token */
    public AuthResponse refreshToken(String refreshToken) {
        // 解析 Refresh Token 获取 userId
        Long userId;
        try {
            userId = jwtUtil.getUserId(refreshToken);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Refresh Token 无效或已过期");
        }

        // 检查 Refresh Token 是否存在于 Redis（未被撤销）
        String stored = redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + userId);
        if (stored == null || !stored.equals(refreshToken)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Refresh Token 已失效");
        }

        // 签发新的 Access Token（Refresh Token 轮换：旧的删除，新的存入）
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "账号不存在或已被禁用");
        }

        String newAccessToken = jwtUtil.generateAccessToken(userId);
        String newRefreshToken = jwtUtil.generateRefreshToken(userId);

        // 失效旧 Refresh Token
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);
        // 存储新 Refresh Token
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + userId,
                newRefreshToken,
                jwtUtil.getRemainingSeconds(newRefreshToken),
                TimeUnit.SECONDS);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .user(toUserVO(user))
                .build();
    }

    /** 获取用户 — 缓存 30 分钟，更新资料时失效 */
    public UserVO getCurrentUser(Long userId) {
        String cacheKey = CacheService.KEY_USER + userId;
        Optional<UserVO> cached = cacheService.get(cacheKey, UserVO.class);
        if (cached.isPresent()) return cached.get();

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        UserVO vo = toUserVO(user);
        cacheService.set(cacheKey, vo, CacheService.TTL_USER);
        return vo;
    }

    public UserVO updateProfile(Long userId, UpdateUserRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }

        if (request.getNickname() != null) {
            user.setNickname(request.getNickname());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }
        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }
        if (request.getLocation() != null) {
            user.setLocation(request.getLocation());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar());
        }

        userMapper.updateById(user);

        // 失效用户缓存
        cacheService.delete(CacheService.KEY_USER + userId);

        return toUserVO(user);
    }

    /** 修改密码 — 失效用户缓存 */
    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "原密码错误");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);

        cacheService.delete(CacheService.KEY_USER + userId);
    }

    /** 搜索用户（按用户名或昵称模糊匹配） */
    public PageResult<UserVO> searchUsers(String keyword, int page, int pageSize) {
        Page<User> pageReq = new Page<>(page, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .and(w -> w.like(User::getUsername, keyword).or().like(User::getNickname, keyword))
                .eq(User::getStatus, 1)
                .orderByDesc(User::getCreatedAt);

        IPage<User> result = userMapper.selectPage(pageReq, wrapper);
        List<UserVO> vos = result.getRecords()
                .stream()
                .map(this::toUserVO)
                .toList();

        return new PageResult<>(vos, result.getTotal(), page, pageSize);
    }

    /**
     * 将实体转为 VO（不含关注关系）
     */
    public UserVO toUserVO(User user) {
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .bio(user.getBio())
                .gender(user.getGender())
                .location(user.getLocation())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtUtil.generateAccessToken(user.getId());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId());

        // 存储 refresh token 到 Redis
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + user.getId(),
                refreshToken,
                jwtUtil.getRemainingSeconds(refreshToken),
                TimeUnit.SECONDS);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(toUserVO(user))
                .build();
    }
}