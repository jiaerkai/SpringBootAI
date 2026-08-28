package org.spring.boot.admin.ai.code.config.ai;

import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openaiofficial.OpenAiOfficialChatModel;
import dev.langchain4j.model.openaiofficial.OpenAiOfficialStreamingChatModel;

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
    
    /**
     * 手动创建同步聊天模型的 Bean，并命名为 "qwenChatModel"
     * 如果没有配置url，则需要用下面方式
     */
    @Bean(name = "qwen")
    public ChatModel qwenChatModel() {
        return OpenAiOfficialChatModel.builder()
                .apiKey(dashscopeApiKey)
                .baseUrl(dashscopeBaseUrl)
                .modelName(dashscopeModelName)
                .temperature(0.7)
                .supportedCapabilities(Set.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA))
                .build();
    }

    /**
     * 手动创建流式聊天模型的 Bean，并命名为 "qwenStreamingChatModel"
     * 如果没有配置url，则需要用下面方式
     */
    @Bean(name = "qwenStreaming")
    public StreamingChatModel qwenStreamingChatModel() {
        return OpenAiOfficialStreamingChatModel.builder()
                .apiKey(dashscopeApiKey)
                .baseUrl(dashscopeStreamingBaseUrl)
                .modelName(dashscopeModelName)
                .temperature(0.7)
                .build();
    }
    
    /**
     * deepseek 同步模型：使用 open‑ai‑official 官方SDK
     * Bean名称保持 openAiChatModel，兼容原有调用
     */
    @Bean(name = "deepseek")
    public ChatModel openAiChatModel() {
        return OpenAiOfficialChatModel.builder()
                .apiKey(deepseekApiKey)
                .baseUrl(deepseekBaseUrl)
                .modelName(deepseekModelName)
                .temperature(0.7)
                .build();
    }

    /**
     * deepseek 流式模型：使用 open‑ai‑official 官方SDK
     * Bean名称保持 openAiStreamingChatModel
     */
    @Bean(name = "deepseekStreaming")
    public StreamingChatModel openAiStreamingChatModel() {
        return OpenAiOfficialStreamingChatModel.builder()
                .apiKey(deepseekStreamingApiKey)
                .baseUrl(deepseekStreamingBaseUrl)
                .modelName(deepseekStreamingModelName)
                .temperature(0.7)
                .strictTools(true)
                .build();
    }
}
