package org.spring.boot.admin.ai.code.config.llm;

import java.util.ArrayList;
import java.util.List;

import org.spring.boot.admin.ai.code.dto.ai.LostRegisterOutput;
import org.spring.boot.admin.ai.code.dto.ai.TitleOutput;
import org.spring.boot.admin.ai.code.dto.ai.ToolRouteOutput;
import org.spring.boot.admin.ai.code.config.llm.LlmService;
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
 * 模型能力（是否支持 JSON Schema）由 LlmService 策略提供，不再按 modelCode 硬编码判断
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class AiLowLevelChatUtil {

    // 提示词文件加载器：从 classpath 读取 *.txt 提示词模板
    private final PromptFileLoader promptFileLoader;

    // 构造器注入，Spring 启动时把 PromptFileLoader 实例传进来
    public AiLowLevelChatUtil(PromptFileLoader promptFileLoader) {
        this.promptFileLoader = promptFileLoader;
    }

    /**
     * 构建结构化 ResponseFormat
     * 作用：告诉模型返回 JSON，并尽量约束每个字段的名称、类型和是否必填。
     * 不支持 JSON Schema 的模型只要求返回合法 JSON，字段约束改由提示词兜底。
     *
     * @param llmService  当前使用的模型策略（通义/DeepSeek），用于判断是否支持 JSON Schema
     * @param schemaName  本次结构化结果的 schema 名称，一般和返回对象类名保持一致
     * @param properties  字段清单：每个字段包含名称和类型（string/integer/boolean）
     * @param required    必填字段名称列表
     * @return 可放进 ChatRequest 的响应格式配置
     */
    private ResponseFormat buildResponseFormat(LlmService llmService, String schemaName,
                                               List<SchemaProperty> properties, List<String> required) {
        // 支持 JSON Schema：把字段名、类型、必填项组装成完整的 JSON Schema 发给模型
        if (llmService.isJsonSchemaSupported()) {
            // 创建 JSON 对象结构的构建器
            JsonObjectSchema.Builder builder = JsonObjectSchema.builder();

            // 逐个字段按类型选择对应的添加方法；类型字符串只是标记，最终要映射成 LangChain4j 的具体 API
            for (SchemaProperty property : properties) {
                switch (property.getType()) {
                    case "Integer":
                        // 整数类型字段，例如数量、编号
                        builder.addIntegerProperty(property.getName());
                        break;
                    case "Boolean":
                        // 布尔类型字段，例如登记信息是否填写完整 completed
                        builder.addBooleanProperty(property.getName());
                        break;
                    default:
                        // 其他类型统一按字符串处理（当前实际只有 string）
                        builder.addStringProperty(property.getName());
                        break;
                }
            }

            // 标记哪些字段必须返回；List 转成 String 数组
            builder.required(required.toArray(new String[0]));

            // 组装响应格式：JSON 类型 + 具体的 JSON Schema 结构
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .jsonSchema(JsonSchema.builder()
                            .name(schemaName)
                            .rootElement(builder.build())
                            .build())
                    .build();
        }

        // 不支持 JSON Schema：只要求模型输出合法 JSON，不约束字段类型，避免老模型报错
        return ResponseFormat.builder()
                .type(ResponseFormatType.JSON)
                .build();
    }

    /**
     * 工具路由决策（判断这一轮走登记 / 查询 / 时间 / 闲聊）
     * 模型返回结构化 JSON，后端解析成 ToolRouteOutput 后由业务层分发。
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 本轮之前的对话历史
     * @param userInput      用户本轮输入
     * @return 路由结果（action、keyword、output 等）
     */
    public ToolRouteOutput callToolRoute(LlmService llmService, List<ChatMessage> historyMsgList, String userInput) {
        // 读取路由判断的系统提示词
        String systemPrompt = promptFileLoader.loadPrompt("toolRoute.txt");

        // 定义模型需要返回的字段及类型；这里三个字段都是文本
        List<SchemaProperty> properties = List.of(
                new SchemaProperty("action", "String"),   // 意图动作：register/lost_query/time/chat
                new SchemaProperty("keyword", "String"),  // 模型抽取的检索关键词
                new SchemaProperty("output", "String")    // 模型给用户的说明或追问文案
        );

        // 构建响应格式，并声明三个字段都必填
        ResponseFormat responseFormat = buildResponseFormat(llmService, "ToolRouteOutput",
                properties, List.of("action", "keyword", "output"));

        // 按“系统提示词 -> 历史消息 -> 当前用户消息”的顺序拼装发给模型的消息列表
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        // 构建本次模型请求：消息、响应格式、温度等参数
        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        // 温度越低结果越稳定，分类/路由场景用 0.2
                        .temperature(0.2)
                        .build())
                .build();

        // 同步调用模型，取 AI 回复的纯文本（预期是一段 JSON 字符串）
        String jsonStr = llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
        log.info("工具路由原始返回:{}", jsonStr);

        // 把 JSON 解析成路由对象返回；解析失败会向上抛出，由业务层统一兜底
        return JSON.parseObject(jsonStr, ToolRouteOutput.class);
    }

    /**
     * 失物登记：从用户的自然语言中抽取登记字段
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 对话历史（多轮补充信息时依赖它）
     * @param userInput      用户本轮输入
     * @return 抽取结果；completed=true 表示字段齐全可入库，false 表示还需继续追问
     */
    public LostRegisterOutput callLostRegister(LlmService llmService, List<ChatMessage> historyMsgList, String userInput) {
        // 读取失物登记抽取提示词
        String systemPrompt = promptFileLoader.loadPrompt("registerlost.txt");

        // 定义登记结果字段；completed 是唯一的布尔字段，表示信息是否已收集完整
        List<SchemaProperty> properties = List.of(
                new SchemaProperty("output", "String"),    // 给用户的追问/确认文案
                new SchemaProperty("username", "String"),  // 登记人姓名
                new SchemaProperty("phone", "String"),    // 联系电话
                new SchemaProperty("lostname", "String"),// 物品名称
                new SchemaProperty("losttype", "String"), // 物品特征/类型
                new SchemaProperty("completed", "Boolean")// 信息是否齐全：true/false
        );

        // 六个字段全部必填（是否真正有值由模型根据对话内容判断，缺失时通常给空串）
        ResponseFormat responseFormat = buildResponseFormat(llmService, "LostRegisterOutput",
                properties, List.of("output", "username", "phone", "lostname", "losttype", "completed"));

        // 拼装消息：系统提示词 + 历史 + 当前输入
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        // 抽取类任务略高于路由温度，兼顾表达自然和字段稳定
                        .temperature(0.4)
                        .build())
                .build();

        String jsonStr = llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
        log.info("失物登记原始返回:{}", jsonStr);
        return JSON.parseObject(jsonStr, LostRegisterOutput.class);
    }

    /**
     * 生成会话标题
     * 只根据已有历史消息生成一个简短标题，不包含当前这一轮的用户输入。
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 已有的对话历史
     * @return 标题结果对象
     */
    public TitleOutput callGenTitle(LlmService llmService, List<ChatMessage> historyMsgList) {
        // 读取标题生成提示词
        String systemPrompt = promptFileLoader.loadPrompt("title.txt");

        // 标题只有一个文本字段
        List<SchemaProperty> properties = List.of(
                new SchemaProperty("title", "String")
        );
        ResponseFormat responseFormat = buildResponseFormat(llmService, "TitleOutput",
                properties, List.of("title"));

        // 标题生成只需要系统提示词和历史消息，不需要再追加当前用户消息
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        // 标题允许一定概括性，温度稍高
                        .temperature(0.5)
                        .build())
                .build();

        String jsonStr = llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
        log.info("标题原始返回:{}", jsonStr);
        return JSON.parseObject(jsonStr, TitleOutput.class);
    }

    /**
     * 携带工具结果的同步回答：把工具返回的文本作为上下文，让模型组织成自然语言
     * 用于查询失物、查询时间等“先查工具、再让模型回答”的场景。
     *
     * @param llmService     当前模型策略
     * @param historyMsgList 对话历史
     * @param userInput      用户本轮输入
     * @param toolContext    工具执行结果文本；为空时不额外注入工具上下文
     * @return 模型生成的自然语言回答（非 JSON）
     */
    public String callAnswerWithContext(LlmService llmService, List<ChatMessage> historyMsgList,
                                        String userInput, String toolContext) {
        // 通用对话提示词
        String systemPrompt = promptFileLoader.loadPrompt("commonChat.txt");

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));

        // 工具结果作为一条额外的系统消息注入，并明确要求模型不能编造上下文之外的信息
        if (toolContext != null && !toolContext.isEmpty()) {
            messages.add(SystemMessage.from("以下是系统工具查询到的结果，请基于它回答用户，不要编造工具结果之外的信息：\n" + toolContext));
        }

        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .temperature(0.7)
                        // 最终回答是普通文本，不需要 JSON 结构
                        .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                        .build())
                .build();

        // 同步拿到完整回答文本
        return llmService.getSyncChatModel().chat(chatRequest).aiMessage().text();
    }

    /**
     * 闲聊流式底层调用
     * 模型每产出一小段文本就通过 Flux 推给前端，同时把完整内容追加到缓冲区，供落库使用。
     *
     * @param llmService       当前模型策略（必须是流式模型）
     * @param historyMsgList   对话历史
     * @param userInput        用户本轮输入
     * @param fullAnswerBuffer 调用方传入的字符串缓冲区，用于拼接完整 AI 回答
     * @return 逐段输出的文本流
     */
    public Flux<String> callChatStream(LlmService llmService,
                                       List<ChatMessage> historyMsgList,
                                       String userInput,
                                       StringBuilder fullAnswerBuffer) {

        // 创建单消费者的推送接收器；背压策略为缓存，避免前端消费不及时时丢数据
        Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();

        // 组装系统提示词、历史消息和当前用户消息
        List<ChatMessage> messages = new ArrayList<>();
        String systemPrompt = promptFileLoader.loadPrompt("commonChat.txt");
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);
        messages.add(UserMessage.from(userInput));

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .temperature(0.7)
                        // 闲聊输出普通文本，不做 JSON 结构化约束
                        .responseFormat(ResponseFormat.builder().type(ResponseFormatType.TEXT).build())
                        .build())
                .build();

        // 用长度为 1 的数组保存首字到达时间，lambda 中需要可变容器；0 表示尚未收到第一个分片
        long[] firstTokenMs = {0};

        // 发起流式请求，并注册分片、完成、异常三类回调
        llmService.getStreamChatModel().chat(chatRequest, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String partial) {
                // 第一个文本分片到达时记录首字耗时（只记录一次）
                if (firstTokenMs[0] == 0) {
                    firstTokenMs[0] = System.currentTimeMillis();
                    log.info("[耗时] 流式模型首字到达={}ms", firstTokenMs[0]);
                }

                // 把当前分片推给订阅方（前端）
                sink.tryEmitNext(partial);
                // 同时拼到完整回答缓冲区，流结束后用于保存到数据库
                fullAnswerBuffer.append(partial);
            }

            @Override
            public void onCompleteResponse(ChatResponse response) {
                // 模型输出完毕，关闭数据流
                sink.tryEmitComplete();
            }

            @Override
            public void onError(Throwable throwable) {
                // 流式调用异常时记录日志并把错误传递给订阅方
                log.error("流式大模型调用异常", throwable);
                sink.tryEmitError(throwable);
            }
        });

        // 把 Sinks 转成 Reactor 的 Flux 返回，业务层可继续做完成/异常回调
        return sink.asFlux();
    }

    /**
     * Schema 字段描述（内部载体）
     * 只保存字段名和类型字符串，类型的具体映射在 buildResponseFormat 中完成。
     */
    private static class SchemaProperty {
        // 字段名称，例如 completed
        private final String name;

        // 字段类型标记：string / integer / boolean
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
