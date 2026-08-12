package org.spring.boot.admin.ai.code.dao;

import org.apache.ibatis.annotations.Mapper;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;

/**
 * 失物信息操作
 * 
 * 作者：贾二凯
 */
@Mapper
public interface LostRegisterDao {
	
	/**
	 * 保存
	 */
	public void add(LostRegisterEntity lostRegister)throws Exception;

}
