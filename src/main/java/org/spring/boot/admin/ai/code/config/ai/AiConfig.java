package org.spring.boot.admin.ai.code.config.ai;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

/**
 * 大模型bean手动配置
 * 
 * 作者：贾二凯
 */
@Configuration
public class AiConfig {
	
	//通义千问
    @Value("${dashscope.chat-model.api-key}")
    private String dashscopeApiKey;
    @Value("${dashscope.chat-model.base-url}")
    private String dashscopeBaseUrl;
    @Value("${dashscope.chat-model.model-name}")
    private String dashscopeModelName;
    @Value("${dashscope.streaming-chat-model.api-key}")
    private String dashscopeStreamingApiKey;
    @Value("${dashscope.streaming-chat-model.base-url}")
    private String dashscopeStreamingBaseUrl;
    @Value("${dashscope.streaming-chat-model.model-name}")
    private String dashscopeStreamingModelName;
    
    //deepseek
    @Value("${deepseek.open-ai.chat-model.api-key}")
    private String deepseekApiKey;
    @Value("${deepseek.open-ai.chat-model.base-url}")
    private String deepseekBaseUrl;
    @Value("${deepseek.open-ai.chat-model.model-name}")
    private String deepseekModelName;
    @Value("${deepseek.open-ai.streaming-chat-model.api-key}")
    private String deepseekStreamingApiKey;
    @Value("${deepseek.open-ai.streaming-chat-model.base-url}")
    private String deepseekStreamingBaseUrl;
    @Value("${deepseek.open-ai.streaming-chat-model.model-name}")
    private String deepseekStreamingModelName;
    
    
    @Bean("qwenDefaultParams")
    public OpenAiChatRequestParameters qwenDefaultParams() {
        return OpenAiChatRequestParameters.builder()
                .temperature(0.7)
                .maxCompletionTokens(2048)
                .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                .build();
    }

    @Bean(name = "qwen")
    public ChatModel qwenChatModel(OpenAiChatRequestParameters qwenDefaultParams) {
        return OpenAiChatModel.builder()
                .apiKey(dashscopeApiKey)
                .baseUrl(dashscopeBaseUrl)
                .modelName(dashscopeModelName)
                .defaultRequestParameters(qwenDefaultParams)
                .supportedCapabilities(Set.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA))
                .logRequests(true)
                .logResponses(true)
                .build();
    }

    @Bean(name = "qwenStreaming")
    public StreamingChatModel qwenStreamingChatModel(OpenAiChatRequestParameters qwenDefaultParams) {
        return OpenAiStreamingChatModel.builder()
                .apiKey(dashscopeStreamingApiKey)
                .baseUrl(dashscopeStreamingBaseUrl)
                .modelName(dashscopeStreamingModelName)
                .defaultRequestParameters(qwenDefaultParams)
                .logRequests(true)
                .logResponses(true)
                .build();
    }

    @Bean("deepseekDefaultParams")
    public OpenAiChatRequestParameters deepseekDefaultParams() {
        return OpenAiChatRequestParameters.builder()
                .temperature(0.7)
                .maxCompletionTokens(4096)
                .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                .build();
    }

    @Bean(name = "deepseek")
    public ChatModel deepseekChatModel(OpenAiChatRequestParameters deepseekDefaultParams) {
        Map<String, Object> customParameters = new HashMap<>();
        
        Map<String, String> thinkingMap = new HashMap<>();
        thinkingMap.put("type", "disabled");
        customParameters.put("thinking", thinkingMap);

        return OpenAiChatModel.builder()
                .apiKey(deepseekApiKey)
                .baseUrl(deepseekBaseUrl)
                .modelName(deepseekModelName)
//                .reasoningEffort("low")
//                .returnThinking(true)
//                .sendThinking(true)
                .customParameters(customParameters)
                .defaultRequestParameters(deepseekDefaultParams)
                .logRequests(true)
                .logResponses(true)
                .build();
    }

    @Bean(name = "deepseekStreaming")
    public StreamingChatModel deepseekStreamingChatModel(OpenAiChatRequestParameters deepseekDefaultParams) {
        Map<String, Object> customParameters = new HashMap<>();
        
//        Map<String, String> thinkingMap = new HashMap<>();
//        thinkingMap.put("type", "enabled");
//        
//        customParameters.put("thinking", thinkingMap);
        
        return OpenAiStreamingChatModel.builder()
                .apiKey(deepseekStreamingApiKey)
                .baseUrl(deepseekStreamingBaseUrl)
                .modelName(deepseekStreamingModelName)
//                .reasoningEffort("low")
//                .returnThinking(true)
//                .sendThinking(true)
                .customParameters(customParameters)
                .defaultRequestParameters(deepseekDefaultParams)
                .logRequests(true)
                .logResponses(true)
                .build();
    }
}
