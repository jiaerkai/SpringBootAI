package org.spring.boot.admin.ai.code.config.ai;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantChatCommon;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantIntentionOutput;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantRegisterLost;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantTitle;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;

@Component
public class AiAssistantFactory {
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
}
