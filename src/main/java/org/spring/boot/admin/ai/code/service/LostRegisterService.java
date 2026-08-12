package org.spring.boot.admin.ai.code.service;

import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;

public interface LostRegisterService {
	/**
	 * 保存
	 */
	public void add(LostRegisterEntity lostRegister)throws Exception;
}
