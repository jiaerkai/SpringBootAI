package org.spring.boot.admin.ai.code.config.factory;

import org.spring.boot.admin.ai.code.common.ModelType;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.spring.boot.admin.ai.code.config.factory.service.impl.OpenAiLLMServiceImpl;
import org.spring.boot.admin.ai.code.config.factory.service.impl.QWenLLMServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 模型工厂
 * 
 * 作者：贾二凯
 */
@Component
public class LLMFactory {

//	@Autowired
//    private QWenLLMServiceImpl qWenLLMServiceImpl;
//	@Autowired
//    private OpenAiLLMServiceImpl openAiLLMServiceImpl;
//
//	
//	public LLMService createLLMService(ModelType type) {
//		switch (type) {
//		case OPENAI: {
//			return openAiLLMServiceImpl;
//		}
//		case QWEN: {
//			return qWenLLMServiceImpl;
//		}
//		default:
//			return null;
//		}
//	}
}
