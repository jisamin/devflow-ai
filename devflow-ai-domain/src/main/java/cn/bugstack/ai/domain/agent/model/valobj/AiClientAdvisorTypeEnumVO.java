package cn.bugstack.ai.domain.agent.model.valobj;

import cn.bugstack.ai.domain.agent.service.armory.factory.element.RagAnswerAdvisor;
import lombok.*;
import org.springframework.ai.chat.client.advisor.PromptChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.HashMap;
import java.util.Map;

/**
 * @description: 顾问策略选择
 * @author: Huang MinXia
 * @create: 2026/5/7 23:03
 **/
@Getter
@AllArgsConstructor
@NoArgsConstructor
public enum AiClientAdvisorTypeEnumVO {
    CHAT_MEMORY("ChatMemory", "上下文记忆（内存模式）"){
        @Override
        public Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO,VectorStore vectorStore) {
            AiClientAdvisorVO.ChatMemory chatMemory = aiClientAdvisorVO.getChatMemory();
            return PromptChatMemoryAdvisor.builder(
                    MessageWindowChatMemory.builder()
                            .maxMessages(chatMemory.getMaxMessages())
                            .build()
            ).build();
        }
    },
    RAG_ANSWER("RagAnswer", "知识库") {
        @Override
        public Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO,VectorStore vectorStore) {
            AiClientAdvisorVO.RagAnswer ragAnswer = aiClientAdvisorVO.getRagAnswer();
            return new RagAnswerAdvisor(vectorStore,SearchRequest.builder()
                    .filterExpression(ragAnswer.getFilterExpression())
                    .topK(ragAnswer.getTopK())
                    .build());
        }
    };

    private String code;
    private String info;

    //做静态缓存
    private static final  Map<String,AiClientAdvisorTypeEnumVO> CODE_MAP = new HashMap<>();

    static {
        for (AiClientAdvisorTypeEnumVO value : values()) {
            CODE_MAP.put(value.code,value);
        }
    }

    public abstract Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO, VectorStore vectorStore);

    //对外暴露获取方法
    public static AiClientAdvisorTypeEnumVO getValue(String code) throws RuntimeException {

        AiClientAdvisorTypeEnumVO aiClientAdvisorTypeEnumVO = CODE_MAP.get(code);
        if(null == aiClientAdvisorTypeEnumVO){
            throw new RuntimeException("没有该类型码");
        }
        return aiClientAdvisorTypeEnumVO;
    }

}
