package org.spring.boot.admin.ai.code.aioutput;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * 丢失注册
 * 
 * 作者：贾二凯
 */
@Data
public class LostRegisterOutPut {
	/**
	 * 大模型对用户的输出
	 */
	@Description("大模型对用户的输出")
	private String output;
	/**
	 * 用户姓名
	 */
	@Description("用户姓名")
	private String username;
	/**
	 * 用户手机号
	 */
	@Description("用户手机号")
	private String phone;
	/**
	 * 丢失物品名称
	 */
	@Description("丢失物品名称")
	private String lostname;
	/**
	 * 丢失物品特征
	 */
	@Description("丢失物品特征")
	private String losttype;
	/**
	 * 是否完成登记
	 */
	@Description("是否完成登记")
	private Boolean completed;

}
