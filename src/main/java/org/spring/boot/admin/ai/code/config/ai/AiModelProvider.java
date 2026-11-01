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
    	
    	//根据modelCode获取模型枚举类型
    	AiModelType aiModelType=AiModelType.fromCode(modelCode);
    	ChatModel model;
    	switch (aiModelType) {
		case QWEN:
			model=qwenChatModel;
			break;
		case DEEPSEEK:
			model=deepseekChatModel;
			break;
		default:
			model=qwenChatModel;
			break;
		}
    	return model;
    }

    /**
     * 根据前端modelCode获取【流式模型】
     * 1=通义千问  2=DeepSeek
     */
    public StreamingChatModel getStreamChatModel(String modelCode) {
    	//根据modelCode获取模型枚举类型
    	AiModelType aiModelType=AiModelType.fromCode(modelCode);
    	StreamingChatModel model;
    	switch (aiModelType) {
		case QWEN:
			model=qwenStreamingChatModel;
			break;
		case DEEPSEEK:
			model=deepseekStreamingChatModel;
			break;
		default:
			model=qwenStreamingChatModel;
			break;
		}
    	return model;
    }
}
