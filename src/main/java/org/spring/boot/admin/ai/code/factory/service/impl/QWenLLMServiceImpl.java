package org.spring.boot.admin.ai.code.factory.service.impl;

import org.spring.boot.admin.ai.code.factory.service.LLMService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import dev.langchain4j.community.model.dashscope.QwenChatModel;

/**
 * 通义千问
 * 
 * 作者：贾二凯
 */
@Service
public class QWenLLMServiceImpl implements LLMService{
	@Autowired
	private QwenChatModel qwenChatModel;
	
	/**
	 * 默认
	 */
	public String chat(String prompt) {
		String answer=qwenChatModel.chat(prompt); 
		return answer;
	}
	
	// 动态调用：允许调用方指定 URL、模型、apiKey
    public String chat(String prompt, String apiKey,String baseUrl, String modelName) {
    	QwenChatModel model = QwenChatModel.builder()
            .apiKey(apiKey)
            .baseUrl(baseUrl)
            .modelName(modelName)
            .build();
        return model.chat(prompt);
    }

}
