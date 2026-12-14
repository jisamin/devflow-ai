package cn.bugstack.ai.domain.agent.service.armory;

import cn.bugstack.ai.domain.agent.model.entity.ArmoryCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentEnumVO;
import cn.bugstack.ai.domain.agent.model.valobj.AiClientSystemPromptVO;
import cn.bugstack.ai.domain.agent.model.valobj.AiClientVO;
import cn.bugstack.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpAsyncClient;
import io.modelcontextprotocol.client.McpSyncClient;
import lombok.extern.slf4j.Slf4j;
import org.checkerframework.checker.units.qual.C;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @description: 对话客户端节点
 * @author: Huang MinXia
 * @create: 2026/5/8 10:26
 **/
@Slf4j
@Service
public class AiClientNode  extends AbstractArmorySupport{
    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("AI agent 构建 对话客户端节点 {}", JSON.toJSONString(armoryCommandEntity));

        //获取客户端配置
        List<AiClientVO> list = dynamicContext.getValue(dateName());
        if(null == list || list.isEmpty()){
            log.warn("没有要初始化的对话客户端");
            return router(armoryCommandEntity,dynamicContext);
        }
        //获取系统提示词
        Map<String, AiClientSystemPromptVO> map = dynamicContext.getValue(AiAgentEnumVO.AI_CLIENT_SYSTEM_PROMPT.getDataName());
        for (AiClientVO aiClientVO : list) {
            StringBuilder defaultSystem = new StringBuilder("Ai 智能体 \r\n");
            List<String> promptIdList = aiClientVO.getPromptIdList();
            for (String prompt : promptIdList) {
                defaultSystem.append(System.lineSeparator()).append(prompt);
            }
            //对话模型
             OpenAiChatModel model = getBean(AiAgentEnumVO.AI_CLIENT_MODEL.getBeanName(aiClientVO.getModelId()));
            //mcp
            List<String> mcpIdList = aiClientVO.getMcpIdList();
            List<McpSyncClient> mcpAsyncClients =  new ArrayList<>();
            for (String mcpId : mcpIdList) {
                McpSyncClient mcpSyncClient = getBean(AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getBeanName(mcpId));
                mcpAsyncClients.add(mcpSyncClient);
            }
            //助手
            List<String> advisorIdList = aiClientVO.getAdvisorIdList();
            List<Advisor> advisors = new ArrayList<>();
            for (String advisorId : advisorIdList) {
                Advisor advisor =getBean(AiAgentEnumVO.AI_CLIENT_ADVISOR.getBeanName(advisorId));
                advisors.add(advisor);
            }
            Advisor[] advisorsArray = advisors.toArray(new Advisor[]{});
            //构建对话客户端
            ChatClient client = ChatClient.builder(model)
                    .defaultSystem(defaultSystem.toString())
                    .defaultAdvisors(advisorsArray)
                    .defaultToolCallbacks(new SyncMcpToolCallbackProvider(mcpAsyncClients.toArray(new McpSyncClient[] {})))
                    .build();
            registerBean(beanName(aiClientVO.getClientId()),ChatClient.class,client);
        }

        return router(armoryCommandEntity,dynamicContext);
    }
    @Override
    protected String beanName(String beanId) {
        return AiAgentEnumVO.AI_CLIENT.getBeanName(beanId);
    }

    @Override
    protected String dateName() {
        return AiAgentEnumVO.AI_CLIENT.getDataName();
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return defaultStrategyHandler;
    }
}
