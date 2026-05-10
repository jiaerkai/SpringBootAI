package org.spring.boot.admin.ai.code.prompt;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

/**
 * 法律顾问测试
 * 
 * 作者：贾二凯
 */
@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "qwenChatModel",chatMemoryProvider = "chatMemoryMysqlProvider")
public interface LegalAdvisor {
	
	@SystemMessage("你是一位专业的中国法律顾问，只回答与中国法律相关的问题，输出限制：其他领域的问题禁止回答，直接返回抱歉，我只能回答中国法律相关问题")
	public String answerLegalQuestion(@MemoryId int memoryid,@UserMessage LegalPrompt legalPrompt);
	
	@SystemMessage("你是一位专业的中国法律顾问，只回答与中国法律相关的问题，输出限制：其他领域的问题禁止回答，直接返回抱歉，我只能回答中国法律相关问题")
	@UserMessage("请回答以下法律问题：{{question}}")
	public String answerLegalQuestion(@MemoryId int memoryid,@V("question") String legalPrompt);

}
