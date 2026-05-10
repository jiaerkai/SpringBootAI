package org.spring.boot.admin.ai.code.config.prompt;

import org.spring.boot.admin.ai.code.prompt.NumberPrompt;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.service.AiServices;

@Configuration
public class PromptConfig {
	
	/**
     * 手动创建 NumberPrompt Bean，不携带任何 ChatMemory
     * 使用已有的 qwenChatModel 或 openAiChatModel
     */
    @Bean
    public NumberPrompt numberPrompt(@Qualifier("qwenChatModel") QwenChatModel chatModel) {
        return AiServices.builder(NumberPrompt.class)
        		.chatModel(chatModel)
                // 关键：明确设置 chatMemory 为 null，避免使用任何记忆存储
                .chatMemory(null)
                .build();
    }

}
