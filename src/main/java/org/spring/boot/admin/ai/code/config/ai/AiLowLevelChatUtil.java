package org.spring.boot.admin.ai.code.config.ai;

import java.util.ArrayList;
import java.util.List;

import org.spring.boot.admin.ai.code.aioutput.IntentionOutput;
import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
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
    	this.promptFileLoader=promptFileLoader;
    }

    /**
     * 构建结构化 ResponseFormat
     * 支持 JSON Schema 的模型携带完整 schema；否则只声明 JSON 类型
     *
     * @param llmService 模型策略
     * @param schemaName  schema 名称
     * @param properties 字段清单：name -> 类型（integer/string/boolean）
     * @param required   必填字段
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
        // 不支持 Schema 的模型：只指定 JSON 对象
        return ResponseFormat.builder()
                .type(ResponseFormatType.JSON)
                .build();
    }

    /**
     * 意图识别
     *
     * @param llmService     模型策略
     * @param historyMsgList 历史消息
     * @param userInput      用户输入
     */
    public IntentionOutput callIntention(LLMService llmService, List<ChatMessage> historyMsgList, String userInput) {
        String systemPrompt = promptFileLoader.loadPrompt("getIntention.txt");

        List<SchemaProperty> properties = List.of(
                new SchemaProperty("intention", "integer"),
                new SchemaProperty("output", "string")
        );
        ResponseFormat responseFormat = buildResponseFormat(llmService, "IntentionOutput",
                properties, List.of("intention", "output"));

        // 意图分类
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        .temperature(0.3)
                        .build())
                .build();

        String jsonStr = llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
        log.info("意图原始返回:{}", jsonStr);
        return JSON.parseObject(jsonStr, IntentionOutput.class);
    }

    /**
     * 失物登记
     *
     * @param llmService     模型策略
     * @param historyMsgList 历史消息
     * @param userInput      用户输入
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
     *
     * @param llmService     模型策略
     * @param historyMsgList 历史消息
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
     * 闲聊流式底层调用
     *
     * @param llmService      模型策略
     * @param historyMsgList  截断后的历史消息
     * @param userInput       用户输入
     * @param fullAnswerBuffer 输出参数：收集完整 AI 回答，供外层保存记忆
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

        // 首字时间戳占位：0 表示尚未收到第一个分片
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
