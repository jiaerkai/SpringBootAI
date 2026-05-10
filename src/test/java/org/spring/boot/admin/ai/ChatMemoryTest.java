package org.spring.boot.admin.ai;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.spring.boot.admin.ai.code.aiservice.Assistant;
import org.spring.boot.admin.ai.code.chatmemory.SeparateAssistant;
import org.spring.boot.admin.ai.code.chatmemory.SeparateMySqlAssistant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ChatMemoryTest {
	
	@Autowired
	private Assistant assistant;
	
	@Test
	public void testMemory() {
		String answer=assistant.chat("我是贾二凯");
		log.info(answer);
		String answer1=assistant.chat("我是谁？");
		log.info(answer1);
	}
	
	@Autowired
	private OpenAiChatModel openAiChatModel;
	@Test
	public void testMemory2() {
		
		//构建第一次会话给大模型
		UserMessage userMessage1=UserMessage.userMessage("我是贾二凯");
		ChatResponse chatResponse1=openAiChatModel.chat(userMessage1);
		AiMessage aiMessage1=chatResponse1.aiMessage();
		log.info(aiMessage1.text());
		
		//构建第二次会话给大模型
		UserMessage userMessage2=UserMessage.userMessage("你知道我是谁吗？");
		//将第一次请求+响应+第二次请求一并发给大模型
		ChatResponse chatResponse2=openAiChatModel.chat(Arrays.asList(userMessage1,aiMessage1,userMessage2));
		AiMessage aiMessage2=chatResponse2.aiMessage();
		log.info(aiMessage2.text());
	}
	
	@Test
	public void testMemory3() {
		//创建memory
		MessageWindowChatMemory messageWindowChatMemory=MessageWindowChatMemory.withMaxMessages(10);
		Assistant assistant=AiServices.builder(Assistant.class).chatModel(openAiChatModel).chatMemory(messageWindowChatMemory).build();
		
		String answer=assistant.chat("我是贾二凯");
		log.info(answer);
		String answer1=assistant.chat("我是谁？");
		log.info(answer1);
	}
	
	
	@Test
	public void testMemory4() {
		String answer=assistant.chat("我是贾二凯");
		log.info(answer);
		String answer1=assistant.chat("我是谁？");
		log.info(answer1);
		
	}
	
	
	/**
	 * 带用户隔离的会话记忆
	 */
	@Autowired
	private SeparateAssistant separateAssistant;
	@Test
	public void testMemory5() {
		String answer=separateAssistant.chat(1,"我是贾二凯");
		log.info(answer);
		String answer1=separateAssistant.chat(1,"我是谁？");
		log.info(answer1);
		String answer2=separateAssistant.chat(2,"我是谁？");
		log.info(answer2);
		
	}
	
	
	/**
	 * 带用户隔离的会话记忆
	 */
	@Autowired
	private SeparateMySqlAssistant separateMySqlAssistant;
	
	@Test
	public void testMemory6() {
		String answer=separateMySqlAssistant.chat(1,"我是贾二凯");
		log.info(answer);
		String answer1=separateMySqlAssistant.chat(1,"我是谁？");
		log.info(answer1);
		String answer2=separateMySqlAssistant.chat(2,"我是谁？");
		log.info(answer2);
	}
	
	@Test
	public void testSystemMessage() {
		String answer1=separateMySqlAssistant.chat(1,"今天是几号");
		log.info(answer1);
	}
	
	@Test
	public void testUserInfo() {
		String answer1=separateMySqlAssistant.chat(1, "我是谁？我多大了？", "贾二凯", "10");
		log.info(answer1);
	}

}
