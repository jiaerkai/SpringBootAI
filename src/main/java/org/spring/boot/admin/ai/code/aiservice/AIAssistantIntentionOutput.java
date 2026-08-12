package org.spring.boot.admin.ai.code.aiservice;

import org.spring.boot.admin.ai.code.aioutput.IntentionOutput;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

/**
 * wiringMode = AiServiceWiringMode.EXPLICIT：EXPLICIT：手动指定每个依赖组件的 Bean 名称，精细控制，AUTOMATIC：让框架根据类型自动查找合适的 Bean
 * chatModel = "qwenChatModel"：指定用于同步对话的 ChatModel Bean
 * streamingChatModel = "qwenStreamingChatModel"：指定用于流式对话的 StreamingChatModel Bean
 * chatMemoryProvider = "chatMemoryMysqlProvider"：指定一个自定义的 ChatMemoryProvider Bean，用于管理对话历史
 * tools = "tools"：注入一个或多个 Tool（工具）对象，让 AI 模型能够调用外部函数
 * 
 * 执行流程
 * 
 * AIController 接收前端请求
 * AIChatServiceImpl 业务层
 * AIAssistant（LangChain4j @AiService 代理接口，核心注解逻辑层）
 * 
 * 第一步：解析所有注解，收集变量池:收集 @V 绑定变量 @V("sessionId"),@V("message")如：{"sessionId": "u001","message": "我丢失了工牌，需要登记"}
 * 第二步：加载 System 系统提示词
 * 第三步：渲染 @UserMessage 模板（重点，回答你核心疑问）：当前sessionId：{{sessionId}}；用户当前消息：{{message}} 遍历@V变量 Map，全局替换{{变量名}}占位符 替换后完整发给大模型的用户消息文本 ：当前sessionId：u001；用户当前消息：我丢失了工牌，需要登记
 * 这段渲染完成的字符串，就是@UserMessage最终产出，封装成 UserMessage 对象（人类用户提问）。
 * 第四步：读取会话记忆 chatMemoryMysqlProvider
 * 第五步：组装完整 LLM 请求消息列表（发送给通义千问）
 * 第六步：调用绑定的 chatModel = "qwenChatModel"
 * 大模型返回结构化 JSON → 自动映射 IntentionOutput POJO
 * LLM 根据 system 规则输出结构化文本，示例返回：
 * {
 *	  "intention": 1,
 *	  "output": "已识别你的需求为丢失物品登记，请提供物品名称、丢失时间、丢失地点"
 * }
 * LangChain4j 自动解析 JSON，反射填充到你的 IntentionOutput 实体类，带@Description注解用于约束模型输出字段含义。
 * 回到 AIChatServiceImpl 业务逻辑
 * 拿到填充完成的 intentionOutput 对象
 * 封装 Flux 返回前端
 * 
 * 作者：贾二凯
 */
//@AiService(
//		wiringMode = AiServiceWiringMode.EXPLICIT,
////		chatModel = "qwenChatModel",
////		streamingChatModel = "qwenStreamingChatModel",
//		chatModel = "openAiChatModel",
//		streamingChatModel = "openAiStreamingChatModel"
//		)
@SystemMessage(fromResource = "/getIntention.txt")
public interface AIAssistantIntentionOutput {
	
	/**
	 * 用户意图输出
	 */
	@UserMessage("历史对话上下文：{{historyContext}}；用户最新提问：{{message}}")
	public IntentionOutput intentionOutput(@V("historyContext") String historyContext,@V("message")String message);
}
