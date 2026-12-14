package cn.bugstack.ai.domain.agent.service.armory;

import cn.bugstack.ai.domain.agent.model.entity.ArmoryCommandEntity;
import cn.bugstack.ai.domain.agent.model.valobj.AiAgentEnumVO;
import cn.bugstack.ai.domain.agent.model.valobj.AiClientToolMcpVO;
import cn.bugstack.ai.domain.agent.service.armory.AbstractArmorySupport;
import cn.bugstack.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * @description: 客户端mcp实例化 
 * @author: Huang MinXia
 * @create: 2026/5/6 20:19
 **/
@Service
@Slf4j
public class AiClientToolMcpNode extends AbstractArmorySupport{
    @Resource
    private AiClientModelNode aiClientModelNode;
    @Override
    protected String doApply(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("AI agent 构建 MCP客户端实例化 {}", JSON.toJSON(armoryCommandEntity));
        //获取构建mcp客户端的参数配置
        List<AiClientToolMcpVO> list = dynamicContext.getValue(dateName());
        if(null== list || list.isEmpty()){
            log.warn("没有要初始化的mcp客户端");
            return router(armoryCommandEntity,dynamicContext);
        }
        //构建客户端对象
        for (AiClientToolMcpVO aiClientToolMcpVO : list) {
            //创建对象
            McpSyncClient mcpSyncClient = createMcpSyncClient(aiClientToolMcpVO);
            //注册到容器管理
            registerBean(beanName(aiClientToolMcpVO.getMcpId()),McpSyncClient.class,mcpSyncClient);
        }

        return router(armoryCommandEntity,dynamicContext);
    }
    @Override
    protected String beanName(String beanId){
        return AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getBeanName(beanId);
    }
    @Override
    protected String dateName(){
        return AiAgentEnumVO.AI_CLIENT_TOOL_MCP.getDataName();
    }
    private McpSyncClient createMcpSyncClient(AiClientToolMcpVO aiClientToolMcpVO) {
        //创建mcp客户端对象
        String type = aiClientToolMcpVO.getTransportType();
        switch(type){
            case "sse" ->{
                // http://127.0.0.1:9999/sse?apikey=DElk89iu8Ehhnbu
                //获取sse连接配置
                AiClientToolMcpVO.TransportConfigSse transportConfigSse = aiClientToolMcpVO.getTransportConfigSse();
                //构建sse连接
                String originalBaseUri = transportConfigSse.getBaseUri();
                String baseUri;
                String sseEndpoint;
                int queryParamStartIndex  = originalBaseUri.indexOf("sse");
                if(queryParamStartIndex !=-1){
                    baseUri = originalBaseUri.substring(0,queryParamStartIndex-1);
                    sseEndpoint = originalBaseUri.substring(queryParamStartIndex -1);
                }else {
                    baseUri = originalBaseUri;
                    sseEndpoint = transportConfigSse.getSseEndpoint();
                }
                //为空默认sse
                sseEndpoint = StringUtils.isBlank(sseEndpoint) ? "/sse" : sseEndpoint;
                //初始化连接
                HttpClientSseClientTransport sseClientTransport = HttpClientSseClientTransport
                        .builder(baseUri) // 使用截取后的 baseUri
                        .sseEndpoint(sseEndpoint) // 使用截取或默认的 sseEndpoint
                        .build();

                McpSyncClient mcpSyncClient = McpClient.sync(sseClientTransport).requestTimeout(Duration.ofSeconds(aiClientToolMcpVO.getRequestTimeout())).build();
                var init_sse = mcpSyncClient.initialize();
                log.info("MCP服务 sse 初始化连接成功{}",init_sse);
                return mcpSyncClient;
            }


            case "stdio" ->{
                //获取stdio连接配置
                AiClientToolMcpVO.TransportConfigStdio transportConfigStdio = aiClientToolMcpVO.getTransportConfigStdio();
                Map<String, AiClientToolMcpVO.TransportConfigStdio.Stdio> stdioMap = transportConfigStdio.getStdio();
                AiClientToolMcpVO.TransportConfigStdio.Stdio stdio = stdioMap.get(aiClientToolMcpVO.getMcpName());
                //构建stdio连接
                // https://github.com/modelcontextprotocol/servers/tree/main/src/filesystem
                var stdioParams = ServerParameters.builder(stdio.getCommand())
                        .args(stdio.getArgs())
                        .env(stdio.getEnv())
                        .build();

                var mcpClient = McpClient.sync(new StdioClientTransport(stdioParams))
                        .requestTimeout(Duration.ofSeconds(aiClientToolMcpVO.getRequestTimeout())).build();
                //初始化连接
                var init_stdio = mcpClient.initialize();
                log.info("MCP服务 stdio 初始化连接成功{}",init_stdio);
                return mcpClient;
            }


        }
        //一个类型都匹配不到
        throw new RuntimeException("err! transportType " + type + " not exist!");
    }

    @Override
    public StrategyHandler<ArmoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(ArmoryCommandEntity armoryCommandEntity, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientModelNode;
    }
}
