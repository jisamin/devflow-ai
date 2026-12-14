package cn.bugstack.ai.domain.agent.service.armory;

import cn.bugstack.ai.domain.agent.model.valobj.AiAgentEnumVO;
import cn.bugstack.ai.domain.agent.model.valobj.AiClientApiVO;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Service;

import cn.bugstack.ai.domain.agent.model.entity.ArmoryCommandEntity;
import cn.bugstack.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory.DynamicContext;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * @description: 客户端API节点
 */
@Slf4j
@Service
public class AiClientApiNode extends AbstractArmorySupport{
    @Resource
    private AiClientToolMcpNode aiClientToolMcpNode;
    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DynamicContext dynamicContext) throws Exception {
        log.info("AI agent 开始构建{}", JSON.toJSON(armoryCommandEntity));
        //获取客户端配置
        List<AiClientApiVO> list = dynamicContext.getValue(dateName());
        if(list.isEmpty() || null == list){
            log.warn("没有需要初始化的 AI API");
            return null;
        }
        //实例化每个ai客户端
        for (AiClientApiVO aiClientApiVO : list) {
            OpenAiApi openAiApi = OpenAiApi.builder()
                    .apiKey(aiClientApiVO.getApiKey())
                    .baseUrl(aiClientApiVO.getBaseUrl())
                    .completionsPath(aiClientApiVO.getCompletionsPath())
                    .embeddingsPath(aiClientApiVO.getEmbeddingsPath())
                    .build();
            //动态实例化
            registerBean(beanName(aiClientApiVO.getApiId()), OpenAiApi.class,openAiApi);
        }
        return router(armoryCommandEntity,dynamicContext);
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DynamicContext dynamicContext) throws Exception {
        return aiClientToolMcpNode;
    }

    @Override
    protected String beanName(String beanId) {
        return AiAgentEnumVO.AI_CLIENT_API.getBeanName(beanId);
    }

    @Override
    protected String dateName() {
        return AiAgentEnumVO.AI_CLIENT_API.getDataName();
    }
}
