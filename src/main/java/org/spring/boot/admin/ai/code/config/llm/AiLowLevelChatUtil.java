package org.spring.boot.admin.ai.code.config.llm;

import java.util.ArrayList;
import java.util.List;

import org.spring.boot.admin.ai.code.dto.ai.LostRegisterOutput;
import org.spring.boot.admin.ai.code.dto.ai.TitleOutput;
import org.spring.boot.admin.ai.code.dto.ai.ToolRouteOutput;
import org.spring.boot.admin.ai.code.utils.PromptFileLoader;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchema;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * 大模型底层调用工具。
 *
 * <p>负责拼装系统提示词、历史消息、当前用户消息、结构化响应格式，
 * 并完成同步 JSON 解析或流式文本输出。</p>
 *
 * <p>本类不负责意图分发、数据库写入、RAG 检索和会话记忆截断；
 * 这些逻辑由 {@code AIChatServiceImpl} 等业务服务编排。</p>
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class AiLowLevelChatUtil {

    /**
     * 从 classpath 读取提示词文本的加载器。
     */
    private final PromptFileLoader promptFileLoader;

    public AiLowLevelChatUtil(PromptFileLoader promptFileLoader) {
        this.promptFileLoader = promptFileLoader;
    }

    /**
     * 构建模型响应格式。
     *
     * <p>支持 JSON Schema 时，把字段名、类型和必填项转换为完整 Schema；
     * 不支持时只要求返回 JSON 对象，字段约束主要依赖提示词。</p>
     *
     * <p>当前字段类型标记使用首字母大写的
     * {@code String}、{@code Integer}、{@code Boolean}，
     * 与 {@link SchemaProperty#getType()} 中的实际取值保持一致。</p>
     *
     * @param llmService 当前模型策略
     * @param schemaName Schema 名称，通常与返回 DTO 类名一致
     * @param properties 字段定义
     * @param required   必填字段名称
     * @return 可放入 ChatRequest 的响应格式
     */
    private ResponseFormat buildResponseFormat(
            LlmService llmService,
            String schemaName,
            List<SchemaProperty> properties,
            List<String> required) {

        if (llmService.isJsonSchemaSupported()) {
            JsonObjectSchema.Builder builder = JsonObjectSchema.builder();

            for (SchemaProperty property : properties) {
                switch (property.getType()) {
                    case "Integer":
                        builder.addIntegerProperty(property.getName());
                        break;
                    case "Boolean":
                        builder.addBooleanProperty(property.getName());
                        break;
                    default:
                        // 当前结构化字段除整数、布尔外均按字符串处理
                        builder.addStringProperty(property.getName());
                        break;
                }
            }

            builder.required(required.toArray(new String[0]));

            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .jsonSchema(JsonSchema.builder()
                            .name(schemaName)
                            .rootElement(builder.build())
                            .build())
                    .build();
        }

        // 不支持 JSON Schema 的模型仅约束输出合法 JSON，
        // 字段名称、类型和必填关系由提示词以及后续 JSON 解析共同保证
        return ResponseFormat.builder()
                .type(ResponseFormatType.JSON)
                .build();
    }

    /**
     * 调用模型进行工具路由判断。
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 最近的对话历史
     * @param userInput      本轮用户输入
     * @return 路由结构化结果
     */
    public ToolRouteOutput callToolRoute(
            LlmService llmService,
            List<ChatMessage> historyMsgList,
            String userInput) {

        String systemPrompt = promptFileLoader.loadPrompt("toolRoute.txt");

        List<SchemaProperty> properties = List.of(
                new SchemaProperty("action", "String"),
                new SchemaProperty("keyword", "String"),
                new SchemaProperty("output", "String")
        );

        ResponseFormat responseFormat = buildResponseFormat(
                llmService,
                "ToolRouteOutput",
                properties,
                List.of("action", "keyword", "output")
        );

        // 消息顺序：系统提示词 -> 历史消息 -> 当前用户消息
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        .temperature(0.2)
                        .build())
                .build();

        String jsonStr = llmService.getSyncChatModel()
                .chat(chatRequest)
                .aiMessage()
                .text();

        log.info("工具路由原始返回:{}", jsonStr);

        return JSON.parseObject(jsonStr, ToolRouteOutput.class);
    }

    /**
     * 从用户自然语言中抽取失物登记字段。
     *
     * <p>多轮补充信息时，历史消息会参与模型理解。
     * {@code completed=true} 表示模型认为必填字段已收集完整；
     * 字段是否真正合法、是否入库成功仍由业务层判断。</p>
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 对话历史
     * @param userInput      本轮用户输入
     * @return 登记字段抽取结果
     */
    public LostRegisterOutput callLostRegister(
            LlmService llmService,
            List<ChatMessage> historyMsgList,
            String userInput) {

        String systemPrompt =
                promptFileLoader.loadPrompt("registerlost.txt");

        List<SchemaProperty> properties = List.of(
                new SchemaProperty("output", "String"),
                new SchemaProperty("username", "String"),
                new SchemaProperty("phone", "String"),
                new SchemaProperty("lostname", "String"),
                new SchemaProperty("losttype", "String"),
                new SchemaProperty("completed", "Boolean")
        );

        ResponseFormat responseFormat = buildResponseFormat(
                llmService,
                "LostRegisterOutput",
                properties,
                List.of(
                        "output",
                        "username",
                        "phone",
                        "lostname",
                        "losttype",
                        "completed"
                )
        );

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        .temperature(0.4)
                        .build())
                .build();

        String jsonStr = llmService.getSyncChatModel()
                .chat(chatRequest)
                .aiMessage()
                .text();

        log.info("失物登记原始返回:{}", jsonStr);

        return JSON.parseObject(jsonStr, LostRegisterOutput.class);
    }

    /**
     * 根据已有历史生成会话标题。
     *
     * <p>当前调用只传入系统提示词和历史消息，不追加本轮用户输入；
     * 业务层仅在首次对话且会话标题为空时调用。</p>
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 生成标题时可使用的历史消息
     * @return 标题结构化结果
     */
    public TitleOutput callGenTitle(
            LlmService llmService,
            List<ChatMessage> historyMsgList) {

        String systemPrompt = promptFileLoader.loadPrompt("title.txt");

        List<SchemaProperty> properties = List.of(
                new SchemaProperty("title", "String")
        );

        ResponseFormat responseFormat = buildResponseFormat(
                llmService,
                "TitleOutput",
                properties,
                List.of("title")
        );

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        .temperature(0.5)
                        .build())
                .build();

        String jsonStr = llmService.getSyncChatModel()
                .chat(chatRequest)
                .aiMessage()
                .text();

        log.info("标题原始返回:{}", jsonStr);

        return JSON.parseObject(jsonStr, TitleOutput.class);
    }

    /**
     * 携带工具查询结果进行同步回答。
     *
     * <p>工具结果会作为额外的系统消息注入，模型据此组织自然语言。
     * 空上下文时不注入额外消息；具体兜底文案由调用方决定。</p>
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 对话历史
     * @param userInput      当前用户输入
     * @param toolContext    工具或 RAG 检索得到的上下文
     * @return 模型生成的普通文本回答
     */
    public String callAnswerWithContext(
            LlmService llmService,
            List<ChatMessage> historyMsgList,
            String userInput,
            String toolContext) {

        String systemPrompt =
                promptFileLoader.loadPrompt("commonChat.txt");

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));

        if (toolContext != null && !toolContext.isEmpty()) {
            messages.add(SystemMessage.from(
                    "以下是系统工具查询到的结果，请基于它回答用户，"
                            + "不要编造工具结果之外的信息：\n"
                            + toolContext
            ));
        }

        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .temperature(0.7)
                        .responseFormat(ResponseFormat.builder()
                                .type(ResponseFormatType.TEXT)
                                .build())
                        .build())
                .build();

        return llmService.getSyncChatModel()
                .chat(chatRequest)
                .aiMessage()
                .text();
    }

    /**
     * 调用流式模型进行闲聊输出。
     *
     * <p>每个文本分片会同时推送给 Reactor 订阅者并追加到
     * {@code fullAnswerBuffer}，流完成后由业务层保存完整回答。</p>
     *
     * @param llmService       当前模型策略
     * @param historyMsgList   对话历史
     * @param userInput        当前用户输入
     * @param fullAnswerBuffer 用于拼接完整回答的缓冲区
     * @return 文本分片 Flux
     */
    public Flux<String> callChatStream(
            LlmService llmService,
            List<ChatMessage> historyMsgList,
            String userInput,
            StringBuilder fullAnswerBuffer) {

        // 单消费者、带缓冲的 Sink，避免前端消费不及时时直接丢弃分片
        Sinks.Many<String> sink =
                Sinks.many().unicast().onBackpressureBuffer();

        List<ChatMessage> messages = new ArrayList<>();
        String systemPrompt =
                promptFileLoader.loadPrompt("commonChat.txt");
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .temperature(0.7)
                        .responseFormat(ResponseFormat.builder()
                                .type(ResponseFormatType.TEXT)
                                .build())
                        .build())
                .build();

        // 用长度为 1 的数组在 Lambda 中保存首个分片到达时间戳；
        // 0 是尚未收到分片的标记。当前记录的是绝对时间戳，不是请求耗时。
        long[] firstTokenMs = {0};

        llmService.getStreamChatModel().chat(
                chatRequest,
                new StreamingChatResponseHandler() {
                    @Override
                    public void onPartialResponse(String partial) {
                        if (firstTokenMs[0] == 0) {
                            firstTokenMs[0] = System.currentTimeMillis();
                            log.info(
                                    "[耗时] 流式模型首字到达时间戳={}",
                                    firstTokenMs[0]
                            );
                        }

                        sink.tryEmitNext(partial);
                        fullAnswerBuffer.append(partial);
                    }

                    @Override
                    public void onCompleteResponse(ChatResponse response) {
                        sink.tryEmitComplete();
                    }

                    @Override
                    public void onError(Throwable throwable) {
                        log.error("流式大模型调用异常", throwable);
                        sink.tryEmitError(throwable);
                    }
                }
        );

        return sink.asFlux();
    }

    /**
     * JSON Schema 字段定义。
     *
     * <p>当前只保存字段名和类型标记，类型到 LangChain4j Schema API
     * 的映射在 {@link #buildResponseFormat} 中完成。</p>
     */
    private static class SchemaProperty {

        /**
         * 字段名称。
         */
        private final String name;

        /**
         * 字段类型标记，当前使用 String、Integer、Boolean。
         */
        private final String type;

        SchemaProperty(String name, String type) {
            this.name = name;
            this.type = type;
        }

        String getName() {
            return name;
        }

        String getType() {
            return type;
        }
    }
}
