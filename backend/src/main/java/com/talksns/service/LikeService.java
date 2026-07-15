package com.talksns.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.talksns.common.BusinessException;
import com.talksns.common.ErrorCode;
import com.talksns.entity.Like;
import com.talksns.entity.Post;
import com.talksns.mapper.LikeMapper;
import com.talksns.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 点赞业务逻辑 — 写操作后失效帖子详情缓存 */
@Service
@RequiredArgsConstructor
public class LikeService {

    /** 点赞目标类型 */
    public static final String TARGET_POST = "post";

    private final LikeMapper likeMapper;
    private final PostMapper postMapper;
    private final CacheService cacheService;
    private final PostService postService;

    /** 点赞 — 幂等，已点赞则忽略 */
    @Transactional
    public void like(Long userId, Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动态不存在");
        }
        // 唯一键保证幂等，重复点赞静默成功
        if (likeMapper.exists(new LambdaQueryWrapper<Like>()
                .eq(Like::getUserId, userId)
                .eq(Like::getTargetType, TARGET_POST)
                .eq(Like::getTargetId, postId))) {
            return;
        }
        Like like = new Like();
        like.setUserId(userId);
        like.setTargetType(TARGET_POST);
        like.setTargetId(postId);
        likeMapper.insert(like);
        // 更新计数
        post.setLikeCount(post.getLikeCount() + 1);
        postMapper.updateById(post);

        // 失效帖子详情缓存（点赞数变化）
        cacheService.delete(CacheService.KEY_POST_DETAIL + postId);
        // 更新热度分
        postService.updateHotScore(postId);
    }
        @Transactional
        public void unlike (Long userId, Long postId){
            int deleted = likeMapper.delete(new LambdaQueryWrapper<Like>()
                    .eq(Like::getUserId, userId)
                    .eq(Like::getTargetType, TARGET_POST)
                    .eq(Like::getTargetId, postId));
            if (deleted == 0) {
                return;
            }
            Post post = postMapper.selectById(postId);
            if (post != null) {
                post.setLikeCount(Math.max(0, post.getLikeCount() - 1));
                postMapper.updateById(post);
            }

            // 失效帖子详情缓存（点赞数变化）
            cacheService.delete(CacheService.KEY_POST_DETAIL + postId);
            // 更新热度分
            postService.updateHotScore(postId);
        }

        /** 查询用户是否已点赞 */
        public boolean isLiked (Long userId, Long postId){
            if (userId == null || postId == null) return false;
            return likeMapper.exists(new LambdaQueryWrapper<Like>()
                    .eq(Like::getUserId, userId)
                    .eq(Like::getTargetType, TARGET_POST)
                    .eq(Like::getTargetId, postId));
        }
    }