package cn.bugstack.ai.domain.agent.service.execute.flow.step;

import cn.bugstack.ai.domain.agent.model.entity.ExecuteCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentClientFlowConfigVO;
import cn.bugstack.ai.domain.agent.service.execute.flow.step.factory.DefaultFlowAgentExecuteStrategyFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * @description: 根节点加载数据
 * @author: Huang MinXia
 * @create: 2026/5/18 20:42
 **/
@Slf4j
@Service("flowRootNode")
public class RootNode extends AbstractExecuteSupport{
    @Resource
    private Step1McpToolsAnalysisNode step1McpToolsAnalysisNode;
    @Override
    protected String doApply(ExecuteCommandEntity executeCommandEntity, DefaultFlowAgentExecuteStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("=== 流程执行开始 ====");
        log.info("用户输入: {}", executeCommandEntity.getMessage());
        log.info("最大执行步数: {}", executeCommandEntity.getMaxStep());
        log.info("会话ID: {}", executeCommandEntity.getSessionId());

        Map<String, AiAgentClientFlowConfigVO> stringAiAgentClientFlowConfigVOMap = repository.queryAiAgentClientFlowConfig(executeCommandEntity.getAiAgentId());
        dynamicContext.setMaxStep(executeCommandEntity.getMaxStep());
        dynamicContext.setCurrentTask(executeCommandEntity.getMessage());
        dynamicContext.setExecutionHistory(new StringBuilder());
        dynamicContext.setAiAgentClientFlowConfigVOMap(stringAiAgentClientFlowConfigVOMap);
        return router(executeCommandEntity,dynamicContext);
    }

    @Override
    public StrategyHandler<ExecuteCommandEntity, DefaultFlowAgentExecuteStrategyFactory.DynamicContext, String> get(ExecuteCommandEntity executeCommandEntity, DefaultFlowAgentExecuteStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return step1McpToolsAnalysisNode;
    }
}
