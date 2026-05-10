package org.spring.boot.admin.ai.code.tools;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

/**
 * 实现隔离的会话记忆
 * 
 * 作者：贾二凯
 */
@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "qwenChatModel",chatMemoryProvider = "chatMemoryMysqlProvider",tools = "aiserviceTools")
public interface SeparateToolsMySqlAssistant {
	
	/**
	 * 说明：userMessage为输入的值，也就是用户问大模型的问题，把用户提示词（用户问的问题）交给大模型处理
	 * 默认
	 * @param userMessage 用户提示词
	 */
	public String chat(@MemoryId int memoryid, @UserMessage String userMessage);

}
