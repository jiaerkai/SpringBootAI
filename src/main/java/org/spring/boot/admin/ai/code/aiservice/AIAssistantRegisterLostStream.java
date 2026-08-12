package org.spring.boot.admin.ai.code.aiservice;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import reactor.core.publisher.Flux;

/**
 * 流式对话输出
 * 
 * 作者：贾二凯
 */
@SystemMessage(fromResource = "/registerlost.txt")
public interface AIAssistantRegisterLostStream {
	
	/**
     * 失物登记 流式对话输出
     */
    @UserMessage("{{message}}")
    Flux<String> registerLostStream(@MemoryId String username, @V("message") String message);

}
