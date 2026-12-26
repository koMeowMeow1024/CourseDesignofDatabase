package com.scms.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 助手密钥。只从环境变量注入，仓库里不放真实密钥。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {
    private String openaiKey = "";
    private String deepseekKey = "";
    private String dashscopeKey = "";
    private String geminiKey = "";
}
