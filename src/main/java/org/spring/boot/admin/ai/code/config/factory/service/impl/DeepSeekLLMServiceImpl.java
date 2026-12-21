package org.spring.boot.admin.ai.code.config.factory.service.impl;

import java.util.HashMap;
import java.util.Map;

import org.spring.boot.admin.ai.code.config.ai.LlmModelProperties;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.springframework.stereotype.Service;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

/**
 * DeepSeek（OpenAI 兼容模式接入）
 *
 * 作者：贾二凯
 */
@Service
public class DeepSeekLLMServiceImpl implements LLMService {

    private final LlmModelProperties.ModelConfig config;

    private final ChatModel chatModel;
    private final StreamingChatModel streamingChatModel;

    public DeepSeekLLMServiceImpl(LlmModelProperties properties) {
        // 从配置清单中取 code=2 的 DeepSeek 配置
        this.config = properties.getModels().stream()
                .filter(m -> "2".equals(m.getCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("未配置 DeepSeek 模型(code=2)"));

        OpenAiChatRequestParameters params = OpenAiChatRequestParameters.builder()
                .temperature(config.getTemperature())
                .maxCompletionTokens(config.getMaxCompletionTokens())
                .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                .build();

        // DeepSeek 关闭思考（沿用你原配置）
        Map<String, Object> customParameters = new HashMap<>();
        Map<String, String> thinkingMap = new HashMap<>();
        thinkingMap.put("type", "disabled");
        customParameters.put("thinking", thinkingMap);

        this.chatModel = OpenAiChatModel.builder()
                .apiKey(config.getApiKey())
                .baseUrl(config.getBaseUrl())
                .modelName(config.getModelName())
                .customParameters(customParameters)
                .defaultRequestParameters(params)
                .logRequests(true)
                .logResponses(true)
                .build();

        this.streamingChatModel = OpenAiStreamingChatModel.builder()
                .apiKey(config.getApiKey())
                .baseUrl(config.getBaseUrl())
                .modelName(config.getModelName())
                .defaultRequestParameters(params)
                .logRequests(true)
                .logResponses(true)
                .build();
    }

    @Override
    public String getCode() {
        return config.getCode();
    }

    @Override
    public String getName() {
        return config.getName();
    }

    @Override
    public boolean isJsonSchemaSupported() {
        return Boolean.TRUE.equals(config.getJsonSchemaSupported());
    }

    @Override
    public ChatModel getSyncChatModel() {
        return chatModel;
    }

    @Override
    public StreamingChatModel getStreamChatModel() {
        return streamingChatModel;
    }
}
