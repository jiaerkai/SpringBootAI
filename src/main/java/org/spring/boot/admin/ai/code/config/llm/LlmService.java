package org.spring.boot.admin.ai.code.config.llm;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;

/**
 * 大模型统一策略接口。
 *
 * <p>不同模型厂商或不同接入协议各自提供实现类，例如通义千问、DeepSeek。
 * 工厂根据配置中的 {@code code} 选择具体实现，上层对话服务只依赖本接口。</p>
 *
 * 作者：贾二凯
 */
public interface LlmService {

    /**
     * 获取模型编码，例如 "1"、"2"。
     *
     * @return 模型编码
     */
    String getCode();

    /**
     * 获取模型展示名称，可用于前端模型选择列表。
     *
     * @return 模型名称
     */
    String getName();

    /**
     * 当前模型是否支持 JSON Schema 结构化输出。
     *
     * <p>该值来自配置项 {@code json-schema-supported}。
     * 不支持时，结构化调用仍会要求模型返回 JSON，但是否能严格约束字段类型
     * 取决于模型自身能力和提示词。</p>
     *
     * @return 支持返回 true，否则返回 false
     */
    boolean isJsonSchemaSupported();

    /**
     * 获取同步聊天模型，用于路由判断、字段抽取、标题生成等需要完整结果的场景。
     *
     * @return 同步 ChatModel
     */
    ChatModel getSyncChatModel();

    /**
     * 获取流式聊天模型，用于闲聊等需要逐段返回的场景。
     *
     * @return 流式 StreamingChatModel
     */
    StreamingChatModel getStreamChatModel();
}
