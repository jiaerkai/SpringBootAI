package org.spring.boot.admin.ai.code.config.llm.impl;

import java.util.HashMap;
import java.util.Map;

import org.spring.boot.admin.ai.code.config.llm.LlmModelProperties;
import org.spring.boot.admin.ai.code.config.llm.LlmService;
import org.springframework.stereotype.Service;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

/**
 * DeepSeek 模型策略实现。
 *
 * <p>当前同样通过 OpenAI 兼容协议接入，模型编码为配置中的 {@code "2"}。</p>
 *
 * <p>是否使用 JSON Schema 由配置项 {@code json-schema-supported} 控制；
 * 当前同步模型构造时没有像通义实现一样显式声明
 * {@code RESPONSE_FORMAT_JSON_SCHEMA} 能力。</p>
 *
 * 作者：贾二凯
 */
@Service
public class DeepSeekLlmServiceImpl implements LlmService {

    /**
     * 当前 DeepSeek 模型配置。
     */
    private final LlmModelProperties.ModelConfig config;

    /**
     * 同步模型实例。
     */
    private final ChatModel chatModel;

    /**
     * 流式模型实例。
     */
    private final StreamingChatModel streamingChatModel;

    public DeepSeekLlmServiceImpl(LlmModelProperties properties) {
        // 从模型清单中选择 code=2 的 DeepSeek 配置
        this.config = properties.getModels().stream()
                .filter(m -> "2".equals(m.getCode()))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("未配置 DeepSeek 模型(code=2)"));

        // 普通对话默认使用 TEXT 响应格式；结构化请求会在每次调用时覆盖
        OpenAiChatRequestParameters params =
                OpenAiChatRequestParameters.builder()
                        .temperature(config.getTemperature())
                        .maxCompletionTokens(config.getMaxCompletionTokens())
                        .responseFormat(ResponseFormat.builder()
                                .type(ResponseFormatType.TEXT)
                                .build())
                        .build();

        // 沿用原有配置，通过兼容参数关闭思考模式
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
