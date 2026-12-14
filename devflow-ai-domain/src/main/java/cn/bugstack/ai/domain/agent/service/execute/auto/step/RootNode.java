package cn.bugstack.ai.domain.agent.service.execute.auto.step;

import cn.bugstack.ai.domain.agent.model.entity.ExecuteCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentClientFlowConfigVO;
import cn.bugstack.ai.domain.agent.service.execute.auto.step.factory.DefaultAutoAgentExecuteStrategyFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * @description: 加载数据
 * @author: Huang MinXia
 * @create: 2026/5/9 14:45
 **/
@Slf4j
@Service("executeRootNode")
public class RootNode extends AbstractExecuteSupport{
    @Override
    protected String doApply(ExecuteCommandEntity executeCommandEntity, DefaultAutoAgentExecuteStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("agent 装配 根节点{}", JSON.toJSONString(executeCommandEntity));

        log.info("=== 动态多轮执行测试开始 ====");
        log.info("用户输入: {}", executeCommandEntity.getMessage());
        log.info("最大执行步数: {}", executeCommandEntity.getMaxStep());
        log.info("会话ID: {}", executeCommandEntity.getSessionId());

        //获取当前agent的客户端列表
        Map<String, AiAgentClientFlowConfigVO> aiAgentClientFlowConfigVOMap = repository.queryAiAgentClientFlowConfig(executeCommandEntity.getAiAgentId());
        if(null == aiAgentClientFlowConfigVOMap || aiAgentClientFlowConfigVOMap.isEmpty()){
            log.warn("{} agent 没有配置的客户端",executeCommandEntity.getAiAgentId());
            router(executeCommandEntity,dynamicContext);
        }
        dynamicContext.setMaxStep(executeCommandEntity.getMaxStep());
        dynamicContext.setCurrentTask(executeCommandEntity.getMessage());
        dynamicContext.setAiAgentClientFlowConfigVOMap(aiAgentClientFlowConfigVOMap);
        //初始化上下文
        dynamicContext.setExecutionHistory(new StringBuilder());
        return router(executeCommandEntity,dynamicContext);
    }

    @Override
    public StrategyHandler<ExecuteCommandEntity, DefaultAutoAgentExecuteStrategyFactory.DynamicContext, String> get(ExecuteCommandEntity executeCommandEntity, DefaultAutoAgentExecuteStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return getBean("Step1AnalyzerNode");
    }
}
