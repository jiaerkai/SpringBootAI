package org.spring.boot.admin.ai.code.aiservice;

import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

/**
 * 实现会话记忆
 * 
 * 作者：贾二凯
 */
@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "qwenChatModel",chatMemory = "chatMemory")
public interface Assistant {
	
	/**
	 * 默认
	 */
	@UserMessage("你是小王，我的好朋友.{{userMessage}}")//用户提示词，每次会话都会加
	public String chat(@V("userMessage")String userMessage);

}
