package org.spring.boot.admin.ai;

import org.junit.jupiter.api.Test;
import org.spring.boot.admin.ai.code.prompt.LegalAdvisor;
import org.spring.boot.admin.ai.code.prompt.LegalPrompt;
import org.spring.boot.admin.ai.code.prompt.NumberPrompt;
import org.spring.boot.admin.ai.code.prompt.Person;
import org.spring.boot.admin.ai.code.prompt.ReviewType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class PromptTest {
	@Autowired
	private NumberPrompt numberPrompt;
	
	@Test
	public void testInteger() {
		Integer answer=numberPrompt.extractInt("我这个月赚了1000块钱");
		log.info("赚了多钱：{}", answer);
		Long answer1=numberPrompt.extractLong("我这个月赚了1000块钱");
		log.info("赚了多钱：{}", answer1);
	}
	
	@Test
	public void testPerson() {
		Person answer=numberPrompt.extractPerson("我是贾二凯，年龄10岁了");
		log.info("人员信息：{}", answer);
	}
	
	@Test
	public void testIsPositiveReview() {
		boolean answer=numberPrompt.isPositiveReview("这个手机拍照不错，电池也很耐用");
		log.info("评价结果：{}", answer);
	}
	
	@Test
	public void testClassifyReivew() {
		ReviewType answer=numberPrompt.classifyReivew("这个耳机质量一般，但佩戴还不错");
		log.info("评价结果：{}", answer);
	}
	
	@Autowired
	private LegalAdvisor legalAdvisor;
	@Test
	public void testLegalAdvisor() {
		LegalPrompt prompt=new LegalPrompt();
		prompt.setLegal("婚姻");
		prompt.setQuestion("重婚罪");
//		String answer=legalAdvisor.answerLegalQuestion(1,prompt);
		
		String answer=legalAdvisor.answerLegalQuestion(1,"什么是汽车");
		log.info(answer);
	}
}
