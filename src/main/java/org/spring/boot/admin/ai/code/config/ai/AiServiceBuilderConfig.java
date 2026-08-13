package org.spring.boot.admin.ai.code.config.ai;

import org.spring.boot.admin.ai.code.aiservice.AIAssistantChatCommon;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantIntentionOutput;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantRegisterLost;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantTitle;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.service.AiServices;

/**
 * aiservices bean模式
 * 
 * 作者：贾二凯
 */
@Configuration
public class AiServiceBuilderConfig {

//	/**
//	 * 同步模型
//	 */
//	@Autowired
//	private OpenAiChatModel openAiChatModel;
//	/**
//	 * 同步模型
//	 */
//	@Autowired
//	private QwenChatModel qwenChatModel;
//	/**
//	 * 流式模型
//	 */
//	@Autowired
//	private OpenAiStreamingChatModel openAiStreamingChatModel;
//	/**
//	 * 流式模型
//	 */
//	@Autowired
//	private QwenStreamingChatModel qwenStreamingChatModel;
//	/**
//	 * 会话记忆
//	 */
//	@Autowired
//	private ChatMemoryConfig chatMemoryConfig;
//	
//	/**
//     * 通用闲聊-同步AI
//     */
//    @Bean
//    public AIAssistantChatCommon aiAssistantChatCommon() {
//        return AiServices.builder(AIAssistantChatCommon.class)
//                .streamingChatModel(openAiStreamingChatModel)
//                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
//                .build();
//    }
//	
//	
//	/**
//     * 意图识别-同步AI
//     */
//    @Bean
//    public AIAssistantIntentionOutput aiAssistantIntentionOutput() {
//        return AiServices.builder(AIAssistantIntentionOutput.class)
//                .chatModel(openAiChatModel)
//                .build();
//    }
//    
//    /**
//     * 主题总结-同步AI
//     */
//    @Bean
//    public AIAssistantTitle aiAssistantTitleOutput() {
//        return AiServices.builder(AIAssistantTitle.class)
//                .chatModel(openAiChatModel)
//                .build();
//    }
//	
//    /**
//     * 失物登记-同步AI
//     */
//    @Bean
//    public AIAssistantRegisterLost aiAssistantRegisterLost() {
//        return AiServices.builder(AIAssistantRegisterLost.class)
//                .chatModel(openAiChatModel)
//                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
//                .build();
//    }


}
