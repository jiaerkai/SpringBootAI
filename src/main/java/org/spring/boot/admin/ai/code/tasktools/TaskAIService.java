package org.spring.boot.admin.ai.code.tasktools;

import java.util.List;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;
import reactor.core.publisher.Flux;

/**
 * 基于数据库的隔离会话记忆的aiservice
 * 
 * 作者：贾二凯
 */
@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "qwenChatModel",chatMemoryProvider = "chatMemoryMysqlProvider",tools ="taskTools" )
//@AiService(wiringMode = AiServiceWiringMode.EXPLICIT, chatModel = "dashscopeChatModel",streamingChatModel = "dashscopeStreamingChatModel",chatMemoryProvider = "chatMemoryMysqlProvider",tools ="taskTools" )
public interface TaskAIService {
	
	@SystemMessage("""
					
					你是会议智能小助手，你负责提取会议的关键信息，待办事项，执行要求，责任人，任务，时间等内容进行标准化，结构化整理成可下发的任务清单
					
					要求：
				    1. 你必须输出一份格式清晰的会议纪要和任务清单表格（保持当前的输出格式）。
				    2. 在输出表格之前或之后，必须调用「批量任务下发」工具，将表格中提取出的**每一个任务**转换为TaskInfo对象，并以List<TaskInfo>形式传入。
				    3. 每个TaskInfo字段填充规则：
				       - synopsis：本次会议的核心主题
				       - name：责任人
				       - taskName：任务描述
				       - require：执行要求/备注
				       - date：截止时间
				    4. 禁止遗漏任何一条任务，确保表格中的每一行都转化为一个TaskInfo。
				    5. 工具返回结果最终以表格形式展示，且包含会议总结和概要
					
					""")
	public String extractTasks(@MemoryId int memoryId, @UserMessage String userMessage);

}
