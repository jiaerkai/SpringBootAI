package org.spring.boot.admin.ai.code.config.factory.service.impl;

import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import dev.langchain4j.model.openai.OpenAiChatModel;

/**
 * openai
 * 
 * 作者：贾二凯
 */
@Service
public class OpenAiLLMServiceImpl implements LLMService{
//	@Autowired
//	private OpenAiChatModel openAiChatModel;
//	
//	/**
//	 * 默认
//	 */
//	public String chat(String prompt) {
//		String answer=openAiChatModel.chat(prompt); 
//		return answer;
//	}
//	
//	// 动态调用：允许调用方指定 URL、模型、apiKey
//    public String chat(String prompt, String apiKey,String baseUrl, String modelName) {
//        OpenAiChatModel model = OpenAiChatModel.builder()
//            .apiKey(apiKey)
//            .baseUrl(baseUrl)
//            .modelName(modelName)
//            .build();
//        return model.chat(prompt);
//    }
}
