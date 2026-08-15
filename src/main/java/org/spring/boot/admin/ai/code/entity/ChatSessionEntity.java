package org.spring.boot.admin.ai.code.entity;

import java.time.LocalDateTime;

import lombok.Data;

/**
 * 会话
 * 
 * 作者：贾二凯
 */
@Data
public class ChatSessionEntity {
	/**
	 * 主键
	 */
	private Integer id;
	/**
	 * 会话id
	 */
	private String memoryid;
	
	/**
	 * 会话标题
	 */
	private String label;
	
	/**
	 * 创建时间
	 */
	private LocalDateTime date;

}
