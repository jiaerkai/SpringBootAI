package org.spring.boot.admin.ai;

import org.junit.jupiter.api.Test;
import org.spring.boot.admin.ai.code.common.ModelType;
import org.spring.boot.admin.ai.code.config.factory.LLMFactory;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.WanxImageModel;
import dev.langchain4j.data.image.Image;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.output.Response;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class LLMTest {
	@Autowired
	private LLMFactory llmFactory;
	
	@Test
	public void helloWord() {
		OpenAiChatModel model=OpenAiChatModel.builder()
				//测试地址
				.baseUrl("http://langchain4j.dev/demo/openai/v1")
				//模型名称
				.modelName("gpt-4o-mini")
				.build();
		String answer=model.chat("你是谁？");
		log.info(answer);
	}
	
	@Autowired
	private OpenAiChatModel openAiChatModel;
	
	@Test
	public void testStringboot() {
		String answer=openAiChatModel.chat("你是谁");
		log.info(answer);
	}
	
	@Autowired
	private QwenChatModel qwenChatModel;
	
	@Test
	public void testDashScope() {
		String answer=qwenChatModel.chat("你是谁");
		log.info(answer);
	}
	
	@Test
	public void testDashScopeWanx() {
		WanxImageModel wanxImageModel = WanxImageModel.builder()
                .modelName("wanx2.1-t2i-plus") 
                .apiKey("sk-4bb8a3e0b0a24c61beac0a463b3bec08")     
                .build();
		Response<Image> response = wanxImageModel.generate("美女");
		System.out.println(response.content().url());
	}
	
	
	@Test
	public void testAiFactory() {
		LLMService service=llmFactory.createLLMService(ModelType.QWEN);
		String answer=service.chat("你是谁");
		log.info(answer);
	}

}
