package org.spring.boot.admin.ai.code.service;

import reactor.core.publisher.Flux;

/**
 * 用户意图
 * 
 * 作者：贾二凯
 */
public interface AIChatService {

	/**
	 * 调用大模型会话
	 */
	public Flux<String> chatStream(String data);
}
