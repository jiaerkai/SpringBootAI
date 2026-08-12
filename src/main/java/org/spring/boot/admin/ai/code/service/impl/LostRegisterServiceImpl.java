package org.spring.boot.admin.ai.code.service.impl;

import org.spring.boot.admin.ai.code.dao.LostRegisterDao;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class LostRegisterServiceImpl implements LostRegisterService{
	
	@Autowired
	private LostRegisterDao lostRegisterDao;
	
	/**
	 * 保存
	 */
	public void add(LostRegisterEntity lostRegister)throws Exception{
		lostRegisterDao.add(lostRegister);
	}
}
