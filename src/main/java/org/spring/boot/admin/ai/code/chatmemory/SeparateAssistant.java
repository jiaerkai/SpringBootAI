package org.spring.boot.admin.ai.code.chatmemory;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

/**
 * 实现隔离的会话记忆
 * 基于内存
 * 作者：贾二凯
 */
@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "qwenChatModel",chatMemoryProvider = "chatMemoryProvider")
public interface SeparateAssistant {
	
	/**
	 * 默认
	 */
	public String chat(@MemoryId int memoryid, @UserMessage String userMessage);

}
