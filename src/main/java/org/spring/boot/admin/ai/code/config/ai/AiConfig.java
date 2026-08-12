package org.spring.boot.admin.ai.code.config.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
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
    
    /**
     * 手动创建同步聊天模型的 Bean，并命名为 "qwenChatModel"
     * 如果没有配置url，则需要用下面方式
     */
    @Bean(name = "qwenChatModel")
    public QwenChatModel qwenChatModel() {
        return QwenChatModel.builder()
                .apiKey(dashscopeApiKey)
                .modelName(dashscopeModelName)
                .build();
    }

    /**
     * 手动创建流式聊天模型的 Bean，并命名为 "qwenStreamingChatModel"
     * 如果没有配置url，则需要用下面方式
     */
    @Bean(name = "qwenStreamingChatModel")
    public QwenStreamingChatModel qwenStreamingChatModel() {
        return QwenStreamingChatModel.builder()
                .apiKey(dashscopeApiKey)
                .modelName(dashscopeModelName)
                .build();
    }
    
    /**
     * 通义千问
     * 手动创建同步聊天模型的 Bean，并命名为 "qwenChatModel"
     * 如果配置了url，则需要用下面方式
     */
//    @Bean(name = "qwenChatModel")
//    public OpenAiChatModel qwenChatModel() {
//        return OpenAiChatModel.builder()
//                .apiKey(dashscopeApiKey)
//                .baseUrl(dashscopeBaseUrl)
//                .modelName(dashscopeModelName)
//                .build();
//    }

    /**
     * 手动创建流式聊天模型的 Bean，并命名为 "qwenStreamingChatModel"
     * 如果配置了url，则需要用下面方式
     */
//    @Bean(name = "qwenStreamingChatModel")
//    public OpenAiStreamingChatModel qwenStreamingChatModel() {
//        return OpenAiStreamingChatModel.builder()
//                .apiKey(dashscopeApiKey)
//                .baseUrl(dashscopeStreamingBaseUrl)
//                .modelName(dashscopeModelName)
//                .build();
//    }
	
    

    /**
     * deepseek
     * 手动创建同步聊天模型的 Bean，并命名为 "openAiChatModel"
     */
    @Bean(name = "openAiChatModel")
    public OpenAiChatModel openAiChatModel() {
        return OpenAiChatModel.builder()
                .apiKey(deepseekApiKey)
                .baseUrl(deepseekBaseUrl)
                .modelName(deepseekModelName)
                .temperature(0.7)
                .build();
    }

    /**
     * deepseek
     * 手动创建流式聊天模型的 Bean，并命名为 "openAiStreamingChatModel"
     */
    @Bean(name = "openAiStreamingChatModel")
    public OpenAiStreamingChatModel openAiStreamingChatModel() {
        return OpenAiStreamingChatModel.builder()
                .apiKey(deepseekStreamingApiKey)
                .baseUrl(deepseekStreamingBaseUrl)
                .modelName(deepseekStreamingModelName)
                .temperature(0.7)
                .build();
    }
}
