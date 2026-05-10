package org.spring.boot.admin.ai.code.entity;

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
	private Integer userid;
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
	private Date createtime;
	/**
	 * 修改时间
	 */
	private Date updatetime;

}
