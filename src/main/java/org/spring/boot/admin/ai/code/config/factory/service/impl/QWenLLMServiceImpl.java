package org.spring.boot.admin.ai.code.config.factory.service.impl;

import java.util.HashMap;
import java.util.Set;

import org.spring.boot.admin.ai.code.config.ai.LlmModelProperties;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.springframework.stereotype.Service;

import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

/**
 * 通义千问（OpenAI 兼容模式接入）
 *
 * 作者：贾二凯
 */
@Service
public class QWenLLMServiceImpl implements LLMService {

    private final LlmModelProperties.ModelConfig config;

    private final ChatModel chatModel;
    private final StreamingChatModel streamingChatModel;

    public QWenLLMServiceImpl(LlmModelProperties properties) {
        // 从配置清单中取 code=1 的通义配置
        this.config = properties.getModels().stream()
                .filter(m -> "1".equals(m.getCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("未配置通义千问模型(code=1)"));

        OpenAiChatRequestParameters params = OpenAiChatRequestParameters.builder()
                .temperature(config.getTemperature())
                .maxCompletionTokens(config.getMaxCompletionTokens())
                .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                .build();

        // 关闭深度思考（简单分类/结构化场景），避免 reasoning token 拉长等待
        HashMap<String, Object> customParameters = new HashMap<>();
        if (Boolean.TRUE.equals(config.getDisableThinking())) {
            HashMap<String, String> thinkingMap = new HashMap<>();
            thinkingMap.put("type", "disabled");
            customParameters.put("thinking", thinkingMap);
        }

        this.chatModel = OpenAiChatModel.builder()
                .apiKey(config.getApiKey())
                .baseUrl(config.getBaseUrl())
                .modelName(config.getModelName())
                .defaultRequestParameters(params)
                .supportedCapabilities(Set.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA))
                .customParameters(customParameters)
                .logRequests(true)
                .logResponses(true)
                .build();

        this.streamingChatModel = OpenAiStreamingChatModel.builder()
                .apiKey(config.getApiKey())
                .baseUrl(config.getBaseUrl())
                .modelName(config.getModelName())
                .defaultRequestParameters(params)
                .customParameters(customParameters)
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
