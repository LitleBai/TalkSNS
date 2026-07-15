package com.talksns.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/** TalkSNS 配置属性 */
@Data
@ConfigurationProperties(prefix = "talksns")
public class TalkSnsProperties {

    private Jwt jwt = new Jwt();
    private Storage storage = new Storage();
    private Cdn cdn = new Cdn();
    private Minio minio = new Minio();
    private Cos cos = new Cos();
    private Cors cors = new Cors();

    @Data
    public static class Jwt {
        private String secret;
        private long accessTokenExpireSeconds;
        private long refreshTokenExpireSeconds;
    }

    /** 存储提供者配置 */
    @Data
    public static class Storage {
        /** 存储提供者：minio / cos / s3 */
        private String provider = "minio";
    }

    /** CDN 加速域名 */
    @Data
    public static class Cdn {
        /** CDN 域名，为空则使用对象存储直连 URL */
        private String domain = "";
    }

    /** MinIO 连接配置 */
    @Data
    public static class Minio {
        private String endpoint = "http://localhost:9000";
        private String accessKey = "minioadmin";
        private String secretKey = "minioadmin";
        private String bucket = "talksns";
    }

    /** 腾讯云 COS 配置 */
    @Data
    public static class Cos {
        private String secretId;
        private String secretKey;
        private String region = "ap-guangzhou";
        private String bucket;
        /** 可选：CDN 加速域名已通过 talksns.cdn.domain 统一配置 */
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>();
    }
}