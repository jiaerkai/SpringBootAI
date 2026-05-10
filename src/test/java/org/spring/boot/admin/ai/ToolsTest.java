package org.spring.boot.admin.ai;

import org.junit.jupiter.api.Test;
import org.spring.boot.admin.ai.code.tools.SeparateToolsMySqlAssistant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ToolsTest {
	
	@Autowired
	private SeparateToolsMySqlAssistant separateToolsMySqlAssistant;
	
	@Test
	public void testTools() {
		separateToolsMySqlAssistant.chat(1, "2+7等于多少");
	}

}
