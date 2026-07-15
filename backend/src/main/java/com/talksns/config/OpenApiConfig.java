package com.talksns.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI talksnsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TalkSNS API")
                        .description("TalkSNS 社交网络平台 REST API 文档")
                        .version("v1")
                        .contact(new Contact().name("TalkSNS Team")));
    }
}
