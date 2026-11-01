package org.spring.boot.admin.ai.code.config.ai;

import com.alibaba.fastjson2.JSON;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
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

import org.spring.boot.admin.ai.code.aioutput.IntentionOutput;
import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
import org.spring.boot.admin.ai.code.utils.PromptFileLoader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.List;

@Slf4j
@Component
public class AiLowLevelChatUtil {
	@Autowired
	private PromptFileLoader promptFileLoader;

    /**
     * 构建ResponseFormat
     * 意图识别
     */
    public ResponseFormat buildIntentionResponseFormat(String modelCode) {
        if("1".equals(modelCode)){
            // Qwen：完整JsonSchema
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .jsonSchema(JsonSchema.builder()
                            .name("IntentionOutput")
                            .rootElement(JsonObjectSchema.builder()
                                    .addIntegerProperty("intention")
                                    .addStringProperty("desc")
                                    .required("intention","desc")
                                    .build())
                            .build())
                    .build();
        }else{
            // DeepSeek json_object：不传递schema，只指定type=JSON
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .build();
        }
    }

    /**
     * 构建ResponseFormat
     * 失物登记
     */
    public ResponseFormat buildLostRegisterResponseFormat(String modelCode) {
        if("1".equals(modelCode)){
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .jsonSchema(JsonSchema.builder()
                            .name("LostRegisterOutPut")
                            .rootElement(JsonObjectSchema.builder()
                                    .addStringProperty("output")
                                    .addStringProperty("username")
                                    .addStringProperty("phone")
                                    .addStringProperty("lostname")
                                    .addStringProperty("losttype")
                                    .addBooleanProperty("completed")
                                    .required("output","username","phone","lostname","losttype","completed")
                                    .build())
                            .build())
                    .build();
        }else{
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .build();
        }
    }

    /**
     * 构建ResponseFormat
     * 标题生成
     */
    public ResponseFormat buildTitleResponseFormat(String modelCode) {
        if("1".equals(modelCode)){
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .jsonSchema(JsonSchema.builder()
                            .name("TitleOutput")
                            .rootElement(JsonObjectSchema.builder()
                                    .addStringProperty("title")
                                    .required("title")
                                    .build())
                            .build()) // ← JsonSchema.build()
                    .build(); 
        }else{
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .build();
        }
    }


    /**
     * 意图识别
     * @param chatModel 模型实例
     * @param modelCode 1 qwen /2 deepseek
     * @param historyMsgList 历史ChatMessage列表
     * @param userInput 用户输入
     */
    public IntentionOutput callIntention(ChatModel chatModel, String modelCode, List<ChatMessage> historyMsgList, String userInput){
        String systemPrompt = promptFileLoader.loadPrompt("getIntention.txt");
        ResponseFormat responseFormat = buildIntentionResponseFormat(modelCode);
        List<ChatMessage> messages = new java.util.ArrayList<>();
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

        String jsonStr = chatModel.chat(chatRequest).aiMessage().text();
        log.info("意图原始返回:{}",jsonStr);
        return JSON.parseObject(jsonStr, IntentionOutput.class);
    }

    /**
     * 失物登记
     * @param chatModel 模型实例
     * @param modelCode 1 qwen /2 deepseek
     * @param historyMsgList 历史ChatMessage列表
     * @param userInput 用户输入
     */
    public LostRegisterOutPut callLostRegister(ChatModel chatModel, String modelCode, List<ChatMessage> historyMsgList, String userInput){
        String systemPrompt = promptFileLoader.loadPrompt("registerlost.txt");
        ResponseFormat responseFormat = buildLostRegisterResponseFormat(modelCode);

        List<ChatMessage> messages = new java.util.ArrayList<>();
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

        String jsonStr = chatModel.chat(chatRequest).aiMessage().text();
        log.info("失物登记原始返回:{}",jsonStr);
        return JSON.parseObject(jsonStr, LostRegisterOutPut.class);
    }

    /**
     * 生成会话标题
     * @param chatModel 模型实例
     * @param modelCode 1 qwen /2 deepseek
     * @param historyMsgList 历史ChatMessage列表
     */
    public TitleOutput callGenTitle(ChatModel chatModel, String modelCode, List<ChatMessage> historyMsgList){
        String systemPrompt = promptFileLoader.loadPrompt("title.txt");
        ResponseFormat responseFormat = buildTitleResponseFormat(modelCode);

        List<ChatMessage> messages = new java.util.ArrayList<>();
        messages.add(SystemMessage.from(systemPrompt));
        messages.addAll(historyMsgList);

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(ChatRequestParameters.builder()
                        .responseFormat(responseFormat)
                        .temperature(0.5)
                        .build())
                .build();

        String jsonStr = chatModel.chat(chatRequest).aiMessage().text();
        log.info("标题原始返回:{}",jsonStr);
        return JSON.parseObject(jsonStr, TitleOutput.class);
    }
    
    /**
     * 闲聊流式底层调用
     * @param streamModel 流式模型
     * @param historyMsgList 截断后的历史消息
     * @param userInput 用户输入
     * @param fullAnswerBuffer 输出参数：用来收集完整AI回答，供外层保存记忆
     * @return Flux<String>
     */
    public Flux<String> callChatStream(StreamingChatModel streamModel,
                                      List<ChatMessage> historyMsgList,
                                      String userInput,
                                      StringBuilder fullAnswerBuffer){

        Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();
        List<ChatMessage> messages = new java.util.ArrayList<>();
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

        streamModel.chat(chatRequest, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String partial) {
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
}
