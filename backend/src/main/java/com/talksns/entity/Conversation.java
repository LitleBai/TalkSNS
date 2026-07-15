package com.talksns.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 会话 — user1_id 始终小于 user2_id，由服务层保证 */
@Data
@TableName("`conversation`")
public class Conversation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long user1Id;
    private Long user2Id;
    private String lastMessage;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createdAt;
}