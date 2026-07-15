package com.talksns.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.common.PageResult;
import com.talksns.entity.Follow;
import com.talksns.entity.User;
import com.talksns.mapper.FollowMapper;
import com.talksns.mapper.UserMapper;
import com.talksns.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 关注关系业务逻辑 */
@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowMapper followMapper;
    private final UserMapper userMapper;
    private final UserService userService;

    /** 关注用户 — 不可重复关注、不可关注自己 */
    @Transactional
    public void follow(Long followerId, Long followeeId) {
        if (followerId.equals(followeeId)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "不能关注自己");
        }
        // 被关注者必须存在且状态正常
        User followee = userMapper.selectById(followeeId);
        if (followee == null || followee.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        // 唯一键保证幂等，重复关注抛出冲突异常
        if (followMapper.exists(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getFollowerId, followerId)
                .eq(Follow::getFolloweeId, followeeId))) {
            throw new BusinessException(ErrorCode.CONFLICT, "已关注该用户");
        }
        Follow follow = new Follow();
        follow.setFollowerId(followerId);
        follow.setFolloweeId(followeeId);
        followMapper.insert(follow);
    }

    /** 取消关注 */
    @Transactional
    public void unfollow(Long followerId, Long followeeId) {
        int deleted = followMapper.delete(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getFollowerId, followerId)
                .eq(Follow::getFolloweeId, followeeId));
        if (deleted == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "未关注该用户");
        }
    }

    /** 判断当前用户是否关注了目标用户 */
    public boolean isFollowing(Long followerId, Long followeeId) {
        if (followerId == null || followeeId == null) return false;
        return followMapper.exists(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getFollowerId, followerId)
                .eq(Follow::getFolloweeId, followeeId));
    }

    /** 粉丝列表 — 关注此用户的其他人 */
    public PageResult<UserVO> getFollowers(Long userId, int page, int pageSize, Long currentUserId) {
        IPage<Follow> followPage = followMapper.selectPage(
                new Page<>(page, pageSize),
                new LambdaQueryWrapper<Follow>()
                        .eq(Follow::getFolloweeId, userId)
                        .orderByDesc(Follow::getCreatedAt));
        // 由 follower 列表转为 UserVO 并注入关注关系
        var list = followPage.getRecords().stream()
                .map(f -> {
                    User u = userMapper.selectById(f.getFollowerId());
                    return this.toUserVO(u, currentUserId);
                })
                .toList();
        return new PageResult<>(list, followPage.getTotal(), page, pageSize);
    }

    /** 关注列表 — 此用户关注的人 */
    public PageResult<UserVO> getFollowing(Long userId, int page, int pageSize, Long currentUserId) {
        IPage<Follow> followPage = followMapper.selectPage(
                new Page<>(page, pageSize),
                new LambdaQueryWrapper<Follow>()
                        .eq(Follow::getFollowerId, userId)
                        .orderByDesc(Follow::getCreatedAt));
        var list = followPage.getRecords().stream()
                .map(f -> {
                    User u = userMapper.selectById(f.getFolloweeId());
                    return this.toUserVO(u, currentUserId);
                })
                .toList();
        return new PageResult<>(list, followPage.getTotal(), page, pageSize);
    }

    /** 关注数 */
    public long countFollowing(Long userId) {
        return followMapper.selectCount(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getFollowerId, userId));
    }

    /** 粉丝数 */
    public long countFollowers(Long userId) {
        return followMapper.selectCount(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getFolloweeId, userId));
    }

    /**
     * 将 User 转为 UserVO 并注入当前用户的关注关系信息
     */
    public UserVO toUserVO(User user, Long currentUserId) {
        UserVO vo = userService.toUserVO(user);
        if (currentUserId == null) return vo;
        vo.setIsFollowing(isFollowing(currentUserId, user.getId()));
        vo.setFollowingCount(countFollowing(user.getId()));
        vo.setFollowerCount(countFollowers(user.getId()));
        return vo;
    }
}