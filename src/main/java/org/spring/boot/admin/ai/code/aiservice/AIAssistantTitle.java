package org.spring.boot.admin.ai.code.aiservice;

import org.spring.boot.admin.ai.code.aioutput.TitleOutput;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

@SystemMessage(fromResource = "/title.txt")
public interface AIAssistantTitle {

	/**
	 * 会话记忆主题总结
	 */
	@UserMessage("历史对话上下文：{{message}}")
	public TitleOutput title(@V("message")String message);
}
