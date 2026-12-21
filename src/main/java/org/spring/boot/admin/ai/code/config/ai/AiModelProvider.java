package org.spring.boot.admin.ai.code.config.ai;

import org.spring.boot.admin.ai.code.config.factory.LLMFactory;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.springframework.stereotype.Service;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;

/**
 * 模型提供者：委托给工厂按 code 取模型
 *
 * 作者：贾二凯
 */
@Service
public class AiModelProvider {

    private final LLMFactory llmFactory;

    public AiModelProvider(LLMFactory llmFactory) {
        this.llmFactory = llmFactory;
    }

    /**
     * 根据 modelCode 获取同步模型
     */
    public ChatModel getSyncChatModel(String modelCode) {
        return llmFactory.getByCode(modelCode).getSyncChatModel();
    }

    /**
     * 根据 modelCode 获取流式模型
     */
    public StreamingChatModel getStreamChatModel(String modelCode) {
        return llmFactory.getByCode(modelCode).getStreamChatModel();
    }

    /**
     * 获取完整策略（需要判断能力，如是否支持 JSON Schema 时使用）
     */
    public LLMService getService(String modelCode) {
        return llmFactory.getByCode(modelCode);
    }
}
