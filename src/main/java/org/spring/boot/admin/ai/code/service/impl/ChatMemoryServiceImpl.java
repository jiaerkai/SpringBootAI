package org.spring.boot.admin.ai.code.service.impl;

import java.util.List;

import org.spring.boot.admin.ai.code.dao.ChatMemoryDao;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional(rollbackFor = Exception.class)
public class ChatMemoryServiceImpl implements ChatMemoryService{
	
	private final ChatMemoryDao chatMemoryDao;
	public ChatMemoryServiceImpl(ChatMemoryDao chatMemoryDao) {
		this.chatMemoryDao = chatMemoryDao;
	}

	/**
	 * 根据会话id查询消息
	 */
	public List<ChatMemoryEntity> getChatMemoryByMemoryId(ChatMemoryEntity chatMemory) throws Exception{
		return chatMemoryDao.getChatMemoryByMemoryId(chatMemory);
	}
	
	/**
	 * 根据会话id修改数据
	 */
	public void updateChatMemoryByMemoryId(ChatMemoryEntity chatMemory) {
		chatMemoryDao.updateChatMemoryByMemoryId(chatMemory);
	}
	
	/**
	 * 根据会话id新增数据
	 */
	public void addChatMemoryByMemoryId(ChatMemoryEntity chatMemory) {
		chatMemoryDao.addChatMemoryByMemoryId(chatMemory);
	}
	
	/**
	 * 根据会话id删除数据
	 */
	public void deleteChatMemoryByMemoryId(ChatMemoryEntity chatMemory) {
		chatMemoryDao.deleteChatMemoryByMemoryId(chatMemory);
	}

}
