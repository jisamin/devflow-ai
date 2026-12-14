package cn.bugstack.ai.config;

import cn.bugstack.ai.domain.agent.model.entity.ArmoryCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentEnumVO;
import cn.bugstack.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import cn.bugstack.ai.types.common.Constants;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @description: 自动装配agent
 * @author: Huang MinXia
 * @create: 2026/5/10 20:17
 **/
@Slf4j
@Configuration
@EnableConfigurationProperties(AiAgentAutoConfigProperties.class)
@ConditionalOnProperty(prefix = "spring.ai.agent.auto-config", name = "enabled", havingValue = "true")
public class AiAgentAutoConfiguration {
    @Resource
    private AiAgentAutoConfigProperties aiAgentAutoConfigProperties;
    @Resource
    private DefaultArmoryStrategyFactory defaultArmoryStrategyFactory;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("AI Agent 自动装配开始，配置: {}", aiAgentAutoConfigProperties);

        boolean enable = Boolean.TRUE.equals(aiAgentAutoConfigProperties.getEnabled());
        if (!enable) {
            log.warn("未启动agent自动装配");
            return;
        }

        //获取客户端列表
        List<String> clientIds = aiAgentAutoConfigProperties.getClientIds();
        if (null == clientIds || clientIds.isEmpty()) {
            log.warn("未配置客户端列表，无法自动装配agent");
            return;
        }
        //提取
        List<String> commandIdList;
        if (clientIds.size() == 1 && clientIds.get(0).contains(Constants.SPLIT)) {
            commandIdList = Arrays.stream(clientIds.get(0).split(Constants.SPLIT))
                    .map(String::trim)
                    .filter(id -> !id.isEmpty())
                    .collect(Collectors.toList());
        } else {
            commandIdList = clientIds;
        }
        log.info("开始自动装配AI客户端，客户端ID列表: {}", commandIdList);
        //初始化
        StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> strategyHandler = defaultArmoryStrategyFactory.getStrategyHandler();
        try {
            strategyHandler.apply(ArmoryCommandEntity.builder()
                    .commandType(AiAgentEnumVO.AI_CLIENT.getCode())
                    .commandIdList(commandIdList)
                    .build(), new DefaultArmoryStrategyFactory.DynamicContext());
            log.info("AI Agent 自动装配完成");
        } catch (Exception e) {
            log.error("AI Agent 自动装配失败", e);
            throw new RuntimeException(e);
        }
    }
}
