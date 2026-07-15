package com.talksns.controller;

import com.talksns.common.PageResult;
import com.talksns.common.Result;
import com.talksns.dto.ChangePasswordRequest;
import com.talksns.dto.UpdateUserRequest;
import com.talksns.security.JwtAuthFilter;
import com.talksns.service.FollowService;
import com.talksns.service.UserService;
import com.talksns.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "用户", description = "用户资料相关接口")
public class UserController {

    private final UserService userService;
    private final FollowService followService;

    @GetMapping("/me")
    @Operation(summary = "获取当前用户信息")
    public Result<UserVO> getCurrentUser(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        UserVO userVO = userService.getCurrentUser(userId);
        return Result.success(userVO);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取用户主页信息（含关注数据）")
    public Result<UserVO> getUserProfile(@PathVariable Long id, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        UserVO userVO = userService.getCurrentUser(id);
        // 注入关注关系信息
        userVO.setIsFollowing(followService.isFollowing(currentUserId, id));
        userVO.setFollowingCount(followService.countFollowing(id));
        userVO.setFollowerCount(followService.countFollowers(id));
        return Result.success(userVO);
    }

    @PutMapping("/me")
    @Operation(summary = "更新个人资料")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateUserRequest updateRequest,
                                        HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        UserVO userVO = userService.updateProfile(userId, updateRequest);
        return Result.success(userVO);
    }

    @PutMapping("/me/password")
    @Operation(summary = "修改密码")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                       HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthFilter.USER_ID_ATTR);
        userService.changePassword(userId, req.getOldPassword(), req.getNewPassword());
        return Result.success();
    }

    @GetMapping("/search")
    @Operation(summary = "搜索用户（按用户名或昵称模糊匹配）")
    public Result<PageResult<UserVO>> search(
            @Parameter(description = "搜索关键词") @RequestParam String keyword,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(userService.searchUsers(keyword.trim(), page, pageSize));
    }
}