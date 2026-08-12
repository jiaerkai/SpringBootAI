package org.spring.boot.admin.ai.code.config.memory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;

@Configuration
public class ChatMemoryConfig {
	@Autowired
	private PersistentChatMemoryStore persistentChatMemoryStore;
	
	
	/**
	 * 基于内存的聊天记忆
	 * @return
	 */
	@Bean
	public ChatMemoryProvider chatMemoryProvider() {
		ChatMemoryProvider chatMemoryProvider=new ChatMemoryProvider() {
			
			@Override
			public ChatMemory get(Object memoryId) {
				// TODO Auto-generated method stub
				MessageWindowChatMemory messageWindowChatMemory=MessageWindowChatMemory.builder()
						.chatMemoryStore(new InMemoryChatMemoryStore())
						.id(memoryId)
						.maxMessages(10)
						.build();
				return messageWindowChatMemory;
			}
		};
		return chatMemoryProvider;
	}
	
	
	/**
	 * 基于数据库的聊天记忆
	 * @return
	 */
	@Bean
	public ChatMemoryProvider chatMemoryMysqlProvider() {
		ChatMemoryProvider chatMemoryProvider=new ChatMemoryProvider() {
			
			@Override
			public ChatMemory get(Object memoryId) {
				// TODO Auto-generated method stub
				MessageWindowChatMemory messageWindowChatMemory=MessageWindowChatMemory.builder()
						.chatMemoryStore(persistentChatMemoryStore)
						.id(memoryId)
						.maxMessages(10)
						.build();
				return messageWindowChatMemory;
			}
		};
		return chatMemoryProvider;
	}

}
