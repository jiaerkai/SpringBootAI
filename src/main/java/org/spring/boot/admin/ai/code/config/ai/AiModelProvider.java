package org.spring.boot.admin.ai.code.config.ai;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

/**
 * 模型提供者
 * 
 * 模型获取逻辑独立，后续新增模型（3=xxx）只需要修改这一个类，不用到处改代码
 */
@Service
public class AiModelProvider {

	@Autowired
    private QwenChatModel qwenChatModel;
	@Autowired
    private QwenStreamingChatModel qwenStreamingChatModel;
	@Autowired
    private OpenAiChatModel openAiChatModel;
	@Autowired
    private OpenAiStreamingChatModel openAiStreamingChatModel;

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
