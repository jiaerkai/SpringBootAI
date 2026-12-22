package org.spring.boot.admin.ai.code.config.ai;

import java.util.ArrayList;
import java.util.List;

import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
import org.spring.boot.admin.ai.code.aioutput.ToolRouteOutput;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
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
 * 底层模型调用工具
 * 模型能力（是否支持 JSON Schema）由 LLMService 策略提供，不再按 modelCode 硬编码判断
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class AiLowLevelChatUtil {

    private final PromptFileLoader promptFileLoader;

    public AiLowLevelChatUtil(PromptFileLoader promptFileLoader) {
        this.promptFileLoader = promptFileLoader;
    }

    /**
     * 构建结构化 ResponseFormat
     */
    private ResponseFormat buildResponseFormat(LLMService llmService, String schemaName,
                                               List<SchemaProperty> properties, List<String> required) {
        if (llmService.isJsonSchemaSupported()) {
            JsonObjectSchema.Builder builder = JsonObjectSchema.builder();
            for (SchemaProperty property : properties) {
                switch (property.getType()) {
                    case "integer":
                        builder.addIntegerProperty(property.getName());
                        break;
                    case "boolean":
                        builder.addBooleanProperty(property.getName());
                        break;
                    default:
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
        return ResponseFormat.builder()
                .type(ResponseFormatType.JSON)
                .build();
    }

    /**
     * 工具路由决策（判断这一轮走登记 / 查询 / 时间 / 闲聊）
     */
    public ToolRouteOutput callToolRoute(LLMService llmService, List<ChatMessage> historyMsgList, String userInput) {
        String systemPrompt = promptFileLoader.loadPrompt("toolRoute.txt");

        List<SchemaProperty> properties = List.of(
                new SchemaProperty("action", "string"),
                new SchemaProperty("keyword", "string"),
                new SchemaProperty("output", "string")
        );
        ResponseFormat responseFormat = buildResponseFormat(llmService, "ToolRouteOutput",
                properties, List.of("action", "keyword", "output"));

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

        String jsonStr = llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
        log.info("工具路由原始返回:{}", jsonStr);
        return JSON.parseObject(jsonStr, ToolRouteOutput.class);
    }

    /**
     * 失物登记
     */
    public LostRegisterOutPut callLostRegister(LLMService llmService, List<ChatMessage> historyMsgList, String userInput) {
        String systemPrompt = promptFileLoader.loadPrompt("registerlost.txt");

        List<SchemaProperty> properties = List.of(
                new SchemaProperty("output", "string"),
                new SchemaProperty("username", "string"),
                new SchemaProperty("phone", "string"),
                new SchemaProperty("lostname", "string"),
                new SchemaProperty("losttype", "string"),
                new SchemaProperty("completed", "boolean")
        );
        ResponseFormat responseFormat = buildResponseFormat(llmService, "LostRegisterOutPut",
                properties, List.of("output", "username", "phone", "lostname", "losttype", "completed"));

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

        String jsonStr = llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
        log.info("失物登记原始返回:{}", jsonStr);
        return JSON.parseObject(jsonStr, LostRegisterOutPut.class);
    }

    /**
     * 生成会话标题
     */
    public TitleOutput callGenTitle(LLMService llmService, List<ChatMessage> historyMsgList) {
        String systemPrompt = promptFileLoader.loadPrompt("title.txt");

        List<SchemaProperty> properties = List.of(
                new SchemaProperty("title", "string")
        );
        ResponseFormat responseFormat = buildResponseFormat(llmService, "TitleOutput",
                properties, List.of("title"));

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

        String jsonStr = llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
        log.info("标题原始返回:{}", jsonStr);
        return JSON.parseObject(jsonStr, TitleOutput.class);
    }

    /**
     * 携带工具结果的同步回答：把工具返回的文本作为上下文，让模型组织成自然语言
     *
     * @param toolContext 工具执行结果文本
     */
    public String callAnswerWithContext(LLMService llmService, List<ChatMessage> historyMsgList,
                                        String userInput, String toolContext) {
        String systemPrompt = promptFileLoader.loadPrompt("commonChat.txt");

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        if (toolContext != null && !toolContext.isEmpty()) {
            messages.add(SystemMessage.from("以下是系统工具查询到的结果，请基于它回答用户，不要编造工具结果之外的信息：\n" + toolContext));
        }
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .temperature(0.7)
                        .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                        .build())
                .build();

        return llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
    }

    /**
     * 闲聊流式底层调用
     */
    public Flux<String> callChatStream(LLMService llmService,
                                       List<ChatMessage> historyMsgList,
                                       String userInput,
                                       StringBuilder fullAnswerBuffer) {

        Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();
        List<ChatMessage> messages = new ArrayList<>();
        String systemPrompt = promptFileLoader.loadPrompt("commonChat.txt");
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .temperature(0.7)
                        .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                        .build())
                .build();

        long[] firstTokenMs = {0};

        llmService.getStreamChatModel().chat(chatRequest, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String partial) {
                if (firstTokenMs[0] == 0) {
                    firstTokenMs[0] = System.currentTimeMillis();
                    log.info("[耗时] 流式模型首字到达={}ms", firstTokenMs[0]);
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
        });
        return sink.asFlux();
    }

    /**
     * Schema 字段描述（内部载体）
     */
    private static class SchemaProperty {
        private final String name;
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
