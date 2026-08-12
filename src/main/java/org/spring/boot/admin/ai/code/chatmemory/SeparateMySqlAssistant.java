package org.spring.boot.admin.ai.code.chatmemory;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

/**
 * 实现隔离的会话记忆
 * 基于数据库
 * 作者：贾二凯
 */
@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "qwenChatModel",chatMemoryProvider = "chatMemoryMysqlProvider")
public interface SeparateMySqlAssistant {
	
	/**
	 * 说明：userMessage为输入的值，也就是用户问大模型的问题，把用户提示词（用户问的问题）交给大模型处理
	 * 默认
	 * @param userMessage 用户提示词
	 */
	@SystemMessage(fromResource = "SystemMessage.txt")//系统提示词，整个会话只加一次
	public String chat(@MemoryId int memoryid, @UserMessage String userMessage);
	
	/**
	 * 说明：userMessage为输入的值，也就是用户问大模型的问题，把用户提示词（用户问的问题）和业务参数（数据库查询的业务数据）交给大模型处理
	 * 默认
	 * @param userMessage 用户提示词
	 * @param chat 业务参数
	 */
	@SystemMessage(fromResource = "SystemMessage.txt")//系统提示词，整个会话只加一次
	public String chat(@MemoryId int memoryid, @UserMessage String userMessage,@V("name") String name,@V("age") String age); 

}
