package org.spring.boot.admin.ai.code.aioutput;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * 工具路由决策输出
 * action: register=失物登记；lost_query=失物查询；time=查询当前时间；chat=普通闲聊
 *
 * 作者：贾二凯
 */
@Data
public class ToolRouteOutput {

    @Description("动作枚举：register=失物登记，lost_query=失物查询，time=查询当前时间，chat=普通闲聊")
    private String action;

    @Description("失物查询关键字，其余动作留空字符串")
    private String keyword;

    @Description("用户意图简述")
    private String output;
}
