package org.spring.boot.admin.ai.code.tools;

import org.springframework.stereotype.Component;

import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class Tools {
	
	@Tool("四项失物资料齐全后调用登记入库")
	public String getUserClass(String userName) {
		log.info("调用班级tools");
		return "四班";
	}

}
