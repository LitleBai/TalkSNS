package com.talksns.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "更新用户资料请求")
public class UpdateUserRequest {

    @Size(max = 30, message = "昵称最长 30 个字符")
    @Schema(description = "昵称", example = "小明")
    private String nickname;

    @Size(max = 500, message = "简介最长 500 个字符")
    @Schema(description = "个人简介", example = "Hello TalkSNS!")
    private String bio;

    @Schema(description = "性别：0 未知 1 男 2 女", example = "1")
    private Integer gender;

    @Size(max = 100, message = "所在地最长 100 个字符")
    @Schema(description = "所在地", example = "北京")
    private String location;

    @Schema(description = "头像 URL")
    private String avatar;
}