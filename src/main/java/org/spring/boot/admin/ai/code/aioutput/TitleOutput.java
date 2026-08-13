package org.spring.boot.admin.ai.code.aioutput;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

@Data
public class TitleOutput {
	@Description("根据历史对话总结的标题：2到10个汉字")
    private String title;
}
