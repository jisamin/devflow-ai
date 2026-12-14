package cn.bugstack.ai.domain.agent.service.armory;

import cn.bugstack.ai.domain.agent.model.entity.ArmoryCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentEnumVO;
import cn.bugstack.ai.domain.agent.model.valobj.AiClientModelVO;
import cn.bugstack.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.core.ApplicationContext;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @description: 对话模型节点
 * @author: Huang MinXia
 * @create: 2026/5/6 21:43
 **/
@Service
@Slf4j
public class AiClientModelNode extends AbstractArmorySupport{
    @Resource
    private AiClientAdvisorNode aiClientAdvisorNode;

    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("AI agent 构建 模型初始化{}", JSON.toJSON(armoryCommandEntity));
        //获取模型配置
        List<AiClientModelVO> list = dynamicContext.getValue(dateName());
        //获取模型关联api
        for (AiClientModelVO aiClientModelVO : list) {
            OpenAiApi openAiApi = getBean(AiAgentEnumVO.AI_CLIENT_API.getBeanName(aiClientModelVO.getApiId()));
            if(ObjectUtils.isEmpty(openAiApi)){
                log.warn("{}模型没有配置相关API",aiClientModelVO.getModelName());
                return router(armoryCommandEntity,dynamicContext);
            }
            //获取模型关联的mcp列表
            List<String> toolMcpIds = aiClientModelVO.getToolMcpIds();
            List<McpSyncClient> mcpClientList = new ArrayList<>();
            for (String toolMcpId : toolMcpIds) {
                McpSyncClient mcpSyncClient = getBean(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getBeanName(toolMcpId));
                mcpClientList.add(mcpSyncClient);
            }
            //构建对话模型
            OpenAiChatModel chatModel = OpenAiChatModel.builder()
                    .openAiApi(openAiApi)
                    .defaultOptions(
                            OpenAiChatOptions.builder()
                                    .model(aiClientModelVO.getModelName())
                                    .toolCallbacks(new SyncMcpToolCallbackProvider(mcpClientList).getToolCallbacks())
                                    .build())
                    .build();
            //注册到容器
            registerBean(beanName(aiClientModelVO.getModelId()),OpenAiChatModel.class,chatModel);
        }
        return router(armoryCommandEntity,dynamicContext);
    }
    @Override
    protected String beanName(String beanId) {
        return AiAgentEnumVO.AI_CLIENT_MODEL.getBeanName(beanId);
    }

    @Override
    protected String dateName() {
        return AiAgentEnumVO.AI_CLIENT_MODEL.getDataName();
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientAdvisorNode;
    }
}
