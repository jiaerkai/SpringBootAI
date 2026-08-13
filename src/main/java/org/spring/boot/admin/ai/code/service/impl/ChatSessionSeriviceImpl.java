package org.spring.boot.admin.ai.code.service.impl;

import java.util.List;

import org.spring.boot.admin.ai.code.dao.ChatSessionDao;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class ChatSessionSeriviceImpl implements ChatSessionSerivice{
	@Autowired
	private ChatSessionDao chatSessionDao;

	/**
	 * 添加会话
	 */
	public void addSession(ChatSessionEntity chatSession)throws Exception{
		chatSessionDao.addSession(chatSession);
	}
	
	/**
	 * 更新会话标题
	 */
	public void updateSessionTitle(ChatSessionEntity chatSession)throws Exception{
		chatSessionDao.updateSessionTitle(chatSession);
	}
	
	/**
	 * 根据会话id获取会话详细
	 */
	public ChatSessionEntity getSessionById(ChatSessionEntity chatSession)throws Exception{
		return chatSessionDao.getSessionById(chatSession);
	}
	
	
	/**
	 * 获取会话列表
	 */
	public List<ChatSessionEntity> getSession()throws Exception{
		return chatSessionDao.getSession();
	}
}
