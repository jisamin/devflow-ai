package cn.bugstack.ai.test.spring.domain;

import cn.bugstack.ai.Application;
import cn.bugstack.ai.domain.agent.model.entity.ArmoryCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentEnumVO;
import cn.bugstack.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @description:
 * @author: Huang MinXia
 * @create: 2026/5/6 22:33
 **/
@Slf4j
//junit4必须写要不然加载不出spring功能
@RunWith(SpringRunner.class)
@SpringBootTest
public class AgentTest {
    @Resource
    private DefaultArmoryStrategyFactory defaultArmoryStrategyFactory;
    @Resource
    private ApplicationContext applicationContext;

    @Test
   public void test_API() throws Exception {
       //构造参数
       ArmoryCommandEntity armoryCommandEntity = new ArmoryCommandEntity();
       armoryCommandEntity.setCommandType(AiAgentEnumVO.AI_CLIENT.getCode());
       armoryCommandEntity.setCommandIdList(Arrays.asList("3001"));

        StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> strategyHandler = defaultArmoryStrategyFactory.getStrategyHandler();
        strategyHandler.apply(armoryCommandEntity,new DefaultArmoryStrategyFactory.DynamicContext());

        //验证Api
        OpenAiApi openAiApi = (OpenAiApi) applicationContext.getBean(AiAgentEnumVO.AI_CLIENT_API.getBeanName("1001"));

        log.info("测试结果：{}", openAiApi);

    }
    @Test
    public void test_Modal() throws Exception {
        //构造参数
        ArmoryCommandEntity armoryCommandEntity = new ArmoryCommandEntity();
        List<String> list = new ArrayList<>();
        list.add("3001");
        armoryCommandEntity.setCommandType(AiAgentEnumVO.AI_CLIENT.getCode());
        armoryCommandEntity.setCommandIdList(list);

        StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> strategyHandler = defaultArmoryStrategyFactory.getStrategyHandler();
        strategyHandler.apply(armoryCommandEntity,new DefaultArmoryStrategyFactory.DynamicContext());

        //验证modal
        OpenAiChatModel openAiChatModel = (OpenAiChatModel) applicationContext.getBean(AiAgentEnumVO.AI_CLIENT_MODEL.getBeanName("2001"));
        log.info("模型构建:{}", openAiChatModel);

        // 1. 有哪些工具可以使用
        Prompt prompt = Prompt.builder()
                .messages(new UserMessage(
                        """
                                在 C:\\Users\\18178\\Desktop 创建 txt.md 文件，并且在文件里写上你推荐我今晚吃什么
                                """))
                .build();

        ChatResponse chatResponse = openAiChatModel.call(prompt);

        log.info("测试结果(call):{}", JSON.toJSONString(chatResponse));
    }
    @Test
    public void test_client() throws Exception {
        //构造参数
        ArmoryCommandEntity armoryCommandEntity = new ArmoryCommandEntity();
        List<String> list = new ArrayList<>();
        list.add("3001");
        armoryCommandEntity.setCommandType(AiAgentEnumVO.AI_CLIENT.getCode());
        armoryCommandEntity.setCommandIdList(list);

        StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> strategyHandler = defaultArmoryStrategyFactory.getStrategyHandler();
        strategyHandler.apply(armoryCommandEntity,new DefaultArmoryStrategyFactory.DynamicContext());

        //验证client
        ChatClient client = (ChatClient) applicationContext.getBean(AiAgentEnumVO.AI_CLIENT.getBeanName("3001"));
        log.info("客户端构建:{}", client);

        String content = client.prompt(Prompt.builder()
                .messages(new UserMessage(
                        """
                                我刚才问你什么
                                """))
                .build()).call().content();

        log.info("测试结果(call):{}", content);


    }
}
