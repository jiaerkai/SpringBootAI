package org.spring.boot.admin.ai.code.config.xfyun;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

@Data
@Component
@ConfigurationProperties(prefix = "xfyun")
public class XfyunConfig {
    private String appId;
    private String apiKey;
    private String apiSecret;
}
