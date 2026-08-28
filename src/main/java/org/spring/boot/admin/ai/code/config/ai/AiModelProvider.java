package org.spring.boot.admin.ai.code.config.ai;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;

/**
 * 模型提供者
 * 
 * 模型获取逻辑独立，后续新增模型（3=xxx）只需要修改这一个类，不用到处改代码
 */
@Service
public class AiModelProvider {

	@Autowired
	@Qualifier("qwen")
    private ChatModel qwenChatModel;
    @Autowired
    @Qualifier("qwenStreaming")
    private StreamingChatModel qwenStreamingChatModel;
    @Autowired
    @Qualifier("deepseek")
    private ChatModel deepseekChatModel;
    @Autowired
    @Qualifier("deepseekStreaming")
    private StreamingChatModel deepseekStreamingChatModel;

    /**
     * 根据前端modelCode获取【同步模型】
     * 1=通义千问  2=DeepSeek
     */
    public ChatModel getSyncChatModel(String modelCode) {
        if ("1".equals(modelCode)) {
            return qwenChatModel;
        } else if ("2".equals(modelCode)) {
            return deepseekChatModel;
        }
        // 默认兜底 DeepSeek
        return deepseekChatModel;
    }

    /**
     * 根据前端modelCode获取【流式模型】
     */
    public StreamingChatModel getStreamChatModel(String modelCode) {
        if ("1".equals(modelCode)) {
            return qwenStreamingChatModel;
        } else if ("2".equals(modelCode)) {
            return deepseekStreamingChatModel;
        }
        return deepseekStreamingChatModel;
    }
}
