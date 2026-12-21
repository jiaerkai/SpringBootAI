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

    @Description("意图分析：1=丢失信息登记；2=捡到物品登记；3=失物查询；0=其他")
    private Integer intention;

    @Description("意图简单描述")
    private String output;
}
