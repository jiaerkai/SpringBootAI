package org.spring.boot.admin.ai.code.prompt;

import dev.langchain4j.service.UserMessage;

/**
 * int类型提示词
 * 
 * 作者：贾二凯
 */
public interface NumberPrompt {
	
	@UserMessage("提取数字 {{it}}")
	public Integer extractInt(String text);
	
	@UserMessage("提取数字 {{it}}")
	public Long extractLong(String text);
	
	@UserMessage("提取人员信息 {{it}}")
	public Person extractPerson(String text);
	
	@UserMessage(" {{it}}是否好评?")
	public boolean isPositiveReview(String text);
	
	@UserMessage(" 分析{{it}}评价类型")
	public ReviewType classifyReivew(String text);
	

}
