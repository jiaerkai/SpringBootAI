package org.spring.boot.admin.ai.code.config.ai;

import org.spring.boot.admin.ai.code.aiservice.AIAssistantChatCommon;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantIntentionOutput;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantRegisterLost;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantTitle;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.service.AiServices;

@Component
public class AiAssistantFactory {

	@Autowired
	@Qualifier("qwenChatModel")
    private OpenAiChatModel qwenChatModel;
    @Autowired
    @Qualifier("qwenStreamingChatModel")
    private OpenAiStreamingChatModel qwenStreamingChatModel;
    @Autowired
    @Qualifier("openAiChatModel")
    private OpenAiChatModel openAiChatModel;
    @Autowired
    @Qualifier("openAiStreamingChatModel")
    private OpenAiStreamingChatModel openAiStreamingChatModel;
	@Autowired
    private ChatMemoryConfig chatMemoryConfig;

    /**
     * 构建意图识别Assistant
     */
    public AIAssistantIntentionOutput buildIntentionAssistant(ChatModel model) {
        return AiServices.builder(AIAssistantIntentionOutput.class)
                .chatModel(model)
                .build();
    }

    /**
     * 构建会话标题生成Assistant
     */
    public AIAssistantTitle buildTitleAssistant(ChatModel model) {
        return AiServices.builder(AIAssistantTitle.class)
                .chatModel(model)
                .build();
    }

    /**
     * 构建失物登记表单解析Assistant
     */
    public AIAssistantRegisterLost buildRegisterLostAssistant(ChatModel model) {
        return AiServices.builder(AIAssistantRegisterLost.class)
                .chatModel(model)
                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
                .build();
    }

    /**
     * 构建普通流式对话Assistant
     */
    public AIAssistantChatCommon buildChatCommonAssistant(StreamingChatModel streamModel) {
        return AiServices.builder(AIAssistantChatCommon.class)
                .streamingChatModel(streamModel)
                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
                .build();
    }
    
    /**
     * 根据前端modelCode获取【同步模型】
     * 1=通义千问  2=DeepSeek
     */
    public ChatModel getSyncChatModel(String modelCode) {
        if ("1".equals(modelCode)) {
            return qwenChatModel;
        } else if ("2".equals(modelCode)) {
            return openAiChatModel;
        }
        // 默认兜底 DeepSeek
        return openAiChatModel;
    }

    /**
     * 根据前端modelCode获取【流式模型】
     */
    public StreamingChatModel getStreamChatModel(String modelCode) {
        if ("1".equals(modelCode)) {
            return qwenStreamingChatModel;
        } else if ("2".equals(modelCode)) {
            return openAiStreamingChatModel;
        }
        return openAiStreamingChatModel;
    }
}
