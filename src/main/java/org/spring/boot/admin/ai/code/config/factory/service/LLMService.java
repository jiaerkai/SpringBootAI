package org.spring.boot.admin.ai.code.config.factory.service;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;

/**
 * 大模型统一策略接口
 * 每种模型实现一个，工厂按 code 路由
 *
 * 作者：贾二凯
 */
public interface LLMService {

    /**
     * 模型编码（与前端传的 model 对应）
     */
    String getCode();

    /**
     * 模型展示名
     */
    String getName();

    /**
     * 是否支持 JSON Schema 结构化输出
     */
    boolean isJsonSchemaSupported();

    /**
     * 获取同步模型（意图识别、结构化抽取、标题生成）
     */
    ChatModel getSyncChatModel();

    /**
     * 获取流式模型（闲聊流式输出）
     */
    StreamingChatModel getStreamChatModel();
}
