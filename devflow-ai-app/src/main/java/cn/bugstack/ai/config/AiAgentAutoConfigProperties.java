package cn.bugstack.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @description: 制动装配配置信息
 * @author: Huang MinXia
 * @create: 2026/5/10 20:04
 **/
@Data
@Component
@ConfigurationProperties(prefix = "spring.ai.agent.auto-config")
public class AiAgentAutoConfigProperties {
    /** 是否启动agent自动装配**/
    private Boolean enabled = false;
    /**装配的客户端列表**/
    private List<String> clientIds ;
}
