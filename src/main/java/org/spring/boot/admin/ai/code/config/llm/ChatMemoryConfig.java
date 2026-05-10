package org.spring.boot.admin.ai.code.config.llm;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

@Configuration
public class ChatMemoryConfig {

	/**
	 * chatMemory方法，需要与@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "qwenChatModel",chatMemory = "chatMemory")里面的chatMemory保持一致
	 */
	@Bean
	public ChatMemory chatMemory() {
		MessageWindowChatMemory messageWindowChatMemory=MessageWindowChatMemory.withMaxMessages(10);
		return messageWindowChatMemory;
	}
}
