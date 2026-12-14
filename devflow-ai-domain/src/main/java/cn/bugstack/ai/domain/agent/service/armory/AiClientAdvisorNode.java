package cn.bugstack.ai.domain.agent.service.armory;

import cn.bugstack.ai.domain.agent.model.entity.ArmoryCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentEnumVO;
import cn.bugstack.ai.domain.agent.model.valobj.AiClientAdvisorTypeEnumVO;
import cn.bugstack.ai.domain.agent.model.valobj.AiClientAdvisorVO;
import cn.bugstack.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @description: 顾问节点
 * @author: Huang MinXia
 * @create: 2026/5/8 10:52
 **/
@Service
@Slf4j
public class AiClientAdvisorNode extends AbstractArmorySupport {
    @Resource
    private AiClientNode aiClientNode;
    @Resource
    private VectorStore vectorStore;
    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("AI agent 构建 顾问节点{}", JSON.toJSONString(armoryCommandEntity));
        //获取顾问配置
        List<AiClientAdvisorVO> list = dynamicContext.getValue(dateName());
        if(null == list || list.isEmpty()){
            log.warn("没有要初始化的顾问");
            router(armoryCommandEntity,dynamicContext);
        }
        for (AiClientAdvisorVO aiClientAdvisorVO : list) {
            String type = aiClientAdvisorVO.getAdvisorType();
            AiClientAdvisorTypeEnumVO aiClientAdvisorTypeEnumVO = AiClientAdvisorTypeEnumVO.getValue(type);
            Advisor advisor = aiClientAdvisorTypeEnumVO.createAdvisor(aiClientAdvisorVO, vectorStore);
            registerBean(beanName(aiClientAdvisorVO.getAdvisorId()), Advisor.class, advisor);
        }
        return router(armoryCommandEntity,dynamicContext);
    }
    @Override
    protected String beanName(String beanId){
        return AiAgentEnumVO.AI_CLIENT_ADVISOR.getBeanName(beanId);
    }
    @Override
    protected String dateName(){
        return AiAgentEnumVO.AI_CLIENT_ADVISOR.getDataName();
    }
    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientNode;
    }
}
