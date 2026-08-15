package org.spring.boot.admin.ai.code.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;

@Mapper
public interface ChatSessionDao {

	/**
	 * 添加会话
	 */
	public void addSession(ChatSessionEntity chatSession)throws Exception;
	
	/**
	 * 删除会话
	 */
	public void deleteSession(ChatSessionEntity chatSession)throws Exception;
	
	/**
	 * 更新会话标题
	 */
	public void updateSessionTitle(ChatSessionEntity chatSession)throws Exception;
	
	
	/**
	 * 根据会话id获取会话详细
	 */
	public ChatSessionEntity getSessionById(ChatSessionEntity chatSession)throws Exception;
	
	/**
	 * 获取会话列表
	 */
	public List<ChatSessionEntity> getSession()throws Exception;
}
