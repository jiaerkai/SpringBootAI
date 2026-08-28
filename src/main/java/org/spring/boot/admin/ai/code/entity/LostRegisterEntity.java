package org.spring.boot.admin.ai.code.entity;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class LostRegisterEntity {
	/**
	 * 主键
	 */
	private Integer id;
	/**
	 * 用户姓名
	 */
	private String username;
	/**
	 * 用户电话
	 */
	private String phone;
	/**
	 * 失物名称
	 */
	private String lostname;
	/**
	 * 失物特征
	 */
	private String losttype;
	/**
	 * 添加时间
	 */
	private LocalDateTime time;
	
}
