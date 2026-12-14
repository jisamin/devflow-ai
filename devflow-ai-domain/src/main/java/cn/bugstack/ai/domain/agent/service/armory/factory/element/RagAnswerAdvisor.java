package cn.bugstack.ai.domain.agent.service.armory.factory.element;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionTextParser;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @description: rag
 * @author: Huang MinXia
 * @create: 2026/5/7 22:00
 **/
@Slf4j
public class RagAnswerAdvisor implements BaseAdvisor {
    private final VectorStore vectorStore;
    private final SearchRequest searchRequest;
    private final String userTextAdvise;

    public RagAnswerAdvisor(VectorStore vectorStore, SearchRequest searchRequest) {
        this.vectorStore = vectorStore;
        this.searchRequest = searchRequest;
        this.userTextAdvise = "\nContext information is below, surrounded by ---------------------\n\n---------------------\n{question_answer_context}\n---------------------\n\nGiven the context and provided history information and not prior knowledge,\nreply to the user comment. If the answer is not in the context, inform\nthe user that you can't answer the question.\n";
    }

    /**
     * 拦截客户端请求
     *
     * @param chatClientRequest
     * @param advisorChain
     * @return
     */
    @Override
    public ChatClientRequest before(ChatClientRequest chatClientRequest, AdvisorChain advisorChain) {
        //复制用户请求问题
        Map<String, Object> context = new HashMap<>(chatClientRequest.context());
        log.info("客户端请求上下文：{}",chatClientRequest.context());
        //获取用户原始问题文本
        String userText = chatClientRequest.prompt().getUserMessage().getText();
        //拼接用户问题
        String advisedUserText = userText + System.lineSeparator() + this.userTextAdvise;
        //给提示词添加模板（这里没有添加）
        String query = new PromptTemplate(userText).render();
        //构建检索请求
        SearchRequest searchRequest = SearchRequest.from(this.searchRequest).query(query).filterExpression(doGetFilterExpression(context)).build();
        List<Document> documents = this.vectorStore.similaritySearch(searchRequest);
        //检索到的原文档存入上下文，后续响应拦截写到响应体
        context.put("qa_retrieved_documents", documents);

        String documentContext = documents.stream().map(Document::getText).collect(Collectors.joining(System.lineSeparator()));
        Map<String, Object> advisedUserParams = new HashMap(chatClientRequest.context());
        //将检索到的内容提取出来作为问答上下文
        advisedUserParams.put("question_answer_context", documentContext);

        //返回增强后的请求给框架
        return ChatClientRequest.builder()
                .context(advisedUserParams)
                .prompt(Prompt.builder()
                        .messages(new UserMessage(userTextAdvise)).messages(new AssistantMessage(JSON.toJSONString(advisedUserParams)))
                        .build())
                .build();
    }

    /**
     * 模型响应后拦截
     *
     * @param chatClientResponse
     * @param advisorChain
     * @return
     */
    @Override
    public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
        //拦截响应，在响应上下文写入检索到文档的元数据
        ChatResponse.Builder chatResponseBuilder = ChatResponse.builder().from(chatClientResponse.chatResponse());
        chatResponseBuilder.metadata("qa_retrieved_documents", chatClientResponse.context().get("qa_retrieved_documents"));
        ChatResponse chatResponse = chatResponseBuilder.build();

        return ChatClientResponse.builder()
                .chatResponse(chatResponse)
                .context(chatClientResponse.context())
                .build();
    }
    @Override
    public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain) {
        ChatClientResponse chatClientResponse = callAdvisorChain.nextCall(this.before(chatClientRequest, callAdvisorChain));
        return this.after(chatClientResponse, callAdvisorChain);
    }
    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain streamAdvisorChain) {
        return BaseAdvisor.super.adviseStream(chatClientRequest, streamAdvisorChain);
    }


    @Override
    public int getOrder() {
        return 0;
    }

    //TODO 为什么上下文会有过滤表达式
    //请求拦截时put过就有
    protected Filter.Expression doGetFilterExpression(Map<String, Object> context) {
        //上下文有过滤表达式且不为空返回，否则返回在搜索请求自定义的过滤表达式
        return context.containsKey("qa_filter_expression") && StringUtils.hasText(context.get("qa_filter_expression").toString()) ? (new FilterExpressionTextParser()).parse(context.get("qa_filter_expression").toString()) : this.searchRequest.getFilterExpression();
    }
}
