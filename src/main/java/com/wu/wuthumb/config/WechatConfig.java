package com.wu.wuthumb.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 微信网站应用配置类
 */
@Data
@Component
@ConfigurationProperties(prefix = "wechat.website")
public class WechatConfig {
    
    /**
     * 网站应用AppID
     */
    private String appId;
    
    /**
     * 网站应用AppSecret
     */
    private String appSecret;
    
    /**
     * 授权回调地址
     */
    private String redirectUri;
    
    /**
     * 授权作用域
     */
    private String scope ;
}

