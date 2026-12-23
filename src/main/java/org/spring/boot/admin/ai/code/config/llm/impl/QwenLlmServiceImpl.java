package org.spring.boot.admin.ai.code.config.llm.impl;

import java.util.HashMap;
import java.util.Set;

import org.spring.boot.admin.ai.code.config.llm.LlmModelProperties;
import org.spring.boot.admin.ai.code.config.llm.LlmService;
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
 * 通义千问模型策略实现。
 *
 * <p>当前通过阿里云百炼提供的 OpenAI 兼容协议接入，
 * 模型编码固定为配置中的 {@code "1"}。</p>
 *
 * 作者：贾二凯
 */
@Service
public class QwenLlmServiceImpl implements LlmService {

    /**
     * 当前模型对应的配置项。
     */
    private final LlmModelProperties.ModelConfig config;

    /**
     * 同步模型实例，启动时创建并复用。
     */
    private final ChatModel chatModel;

    /**
     * 流式模型实例，启动时创建并复用。
     */
    private final StreamingChatModel streamingChatModel;

    public QwenLlmServiceImpl(LlmModelProperties properties) {
        // 从模型清单中选择 code=1 的通义千问配置
        this.config = properties.getModels().stream()
                .filter(m -> "1".equals(m.getCode()))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("未配置通义千问模型(code=1)"));

        // 构造默认请求参数。普通对话默认使用 TEXT；
        // 结构化请求会在每次 ChatRequest 中单独指定 JSON 格式。
        OpenAiChatRequestParameters params =
                OpenAiChatRequestParameters.builder()
                        .temperature(config.getTemperature())
                        .maxCompletionTokens(config.getMaxCompletionTokens())
                        .responseFormat(ResponseFormat.builder()
                                .type(ResponseFormatType.TEXT)
                                .build())
                        .build();

        // 关闭深度思考，减少简单分类、抽取场景的等待时间和推理 Token 消耗
        HashMap<String, Object> customParameters = new HashMap<>();
        if (Boolean.TRUE.equals(config.getDisableThinking())) {
            HashMap<String, String> thinkingMap = new HashMap<>();
            thinkingMap.put("type", "disabled");
            customParameters.put("thinking", thinkingMap);
        }

        // 同步模型：声明支持 JSON Schema 能力，并打印请求和响应日志
        this.chatModel = OpenAiChatModel.builder()
                .apiKey(config.getApiKey())
                .baseUrl(config.getBaseUrl())
                .modelName(config.getModelName())
                .defaultRequestParameters(params)
                .supportedCapabilities(
                        Set.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA)
                )
                .customParameters(customParameters)
                .logRequests(true)
                .logResponses(true)
                .build();

        // 流式模型：闲聊场景使用；当前未声明 JSON Schema 能力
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
