package org.spring.boot.admin.ai.code.aioutput;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * 意图分析
 * 
 * 作者：贾二凯
 */
@Data
public class IntentionOutput {
	
	@Description("意图分析：1、代表丢失信息登记；2、找到失物登记；3、失误查询；4、其他")
	private Integer intention;
	
	@Description("大模型对用户的输出")
	private String output;

}
