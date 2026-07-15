package com.talksns.common;

import lombok.Getter;

@Getter
public enum ErrorCode {

    SUCCESS(0, "success"),
    PARAM_INVALID(40001, "参数校验失败"),
    UNAUTHORIZED(40101, "未登录或 Token 无效"),
    FORBIDDEN(40301, "无权限"),
    NOT_FOUND(40401, "资源不存在"),
    CONFLICT(40901, "资源冲突"),
    TOO_MANY_REQUESTS(42901, "请求过于频繁"),
    INTERNAL_ERROR(50001, "服务器内部错误");

    public static final int PARAM_INVALID_CODE = 40001;
    public static final int UNAUTHORIZED_CODE = 40101;
    public static final int FORBIDDEN_CODE = 40301;
    public static final int NOT_FOUND_CODE = 40401;
    public static final int CONFLICT_CODE = 40901;
    public static final int TOO_MANY_REQUESTS_CODE = 42901;
    public static final int INTERNAL_ERROR_CODE = 50001;

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
