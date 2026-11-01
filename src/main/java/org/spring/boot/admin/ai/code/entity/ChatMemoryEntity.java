package org.spring.boot.admin.ai.code.entity;

import java.time.LocalDateTime;
import java.util.Date;

import lombok.Data;

@Data
public class ChatMemoryEntity {
	
	/**
	 * 主键
	 */
	private Integer id;
	/**
	 * 用户主键
	 */
	private String username;
	/**
	 * 独立会话ID（单场对话唯一）
	 */
	private String chatsessionid;
	/**
	 * 复合主键 memoryid = username + "_" + chatSessionId（给LangChain4j使用）
	 */
	private String memoryid;
	/**
	 * 请求、响应消息内容
	 */
	private String message;
	/**
	 * 类型:SYSTEM、USER、AI、TOOL_EXECUTION_RESULT、CUSTOM
	 */
	private String type;
	/**
	 * 创建时间
	 */
	private LocalDateTime createtime;
	/**
	 * 修改时间
	 */
	private LocalDateTime updatetime;

}
