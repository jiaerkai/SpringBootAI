package org.spring.boot.admin.ai;

import org.junit.jupiter.api.Test;
import org.spring.boot.admin.ai.code.aiservice.Assistant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class AIServiceTest {
	
	@Autowired
	private QwenChatModel qwenChatModel;
	
	@Test
	public void testChat() {
		//通过传入Assistant接口和模型返回Assistant代理对象
		Assistant assistant=AiServices.create(Assistant.class, qwenChatModel);
		String answer=assistant.chat("hello 你好");
		log.info(answer);
	}
	
	
	@Autowired
	private Assistant assistant;
	@Test
	public void testAssistant() {
		String answer=assistant.chat("你是谁？");
		log.info(answer);
	}

}
