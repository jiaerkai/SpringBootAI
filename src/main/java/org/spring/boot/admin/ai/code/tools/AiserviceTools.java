package org.spring.boot.admin.ai.code.tools;

import org.springframework.stereotype.Component;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class AiserviceTools {
	
	@Tool(name = "sum",value = "加法运算")
	public int sum(@ToolMemoryId int memoryId,@P(value = "加数1",required = true)int a,@P(value = "加数2",required = true)int b) {
		log.info("加法");
		log.info("memoryId:{}",memoryId);
		return a+b;
	}

}
