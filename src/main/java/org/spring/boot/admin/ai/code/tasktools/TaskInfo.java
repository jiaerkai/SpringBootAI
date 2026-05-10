package org.spring.boot.admin.ai.code.tasktools;

import lombok.Data;

@Data
public class TaskInfo {
	
	/**
	 * 概要
	 */
	private String synopsis;
	/**
	 * 责任人
	 */
	private String name;
	/**
	 * 任务
	 */
	private String taskName;
	
	/**
	 * 执行要求
	 */
	private String require;
	
	/**
	 * 执行时间
	 */
	private String date;

}
