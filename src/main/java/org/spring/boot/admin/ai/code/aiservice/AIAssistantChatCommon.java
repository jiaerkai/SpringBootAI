package org.spring.boot.admin.ai.code.aiservice;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import reactor.core.publisher.Flux;

/**
 * 通用闲聊对话AiService
 * 挂载数据库记忆，支持多轮闲聊上下文，自动保存聊天记录
 */
@SystemMessage(fromResource = "/commonChat.txt")
public interface AIAssistantChatCommon {

	/**
     * 通用闲聊对话
     * @param username 会话ID MemoryId
     * @param message 用户提问
     * @return 闲聊回答文本
     */
    @UserMessage("{{message}}")
    Flux<String> commonChat(@MemoryId String username, @V("message") String message);
}
