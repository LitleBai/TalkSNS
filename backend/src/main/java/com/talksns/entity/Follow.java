package com.talksns.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 关注关系实体 — follower 关注 followee */
@Data
@TableName("`follow`")
public class Follow {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关注者 ID */
    private Long followerId;

    /** 被关注者 ID */
    private Long followeeId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}