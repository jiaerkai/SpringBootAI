package org.spring.boot.admin.ai.code.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;

@Mapper
public interface ChatMemoryDao {
	
	/**
	 * 根据会话id查询消息
	 */
	public List<ChatMemoryEntity> getChatMemoryByMemoryId(ChatMemoryEntity chatMemory) throws Exception;
	
	/**
	 * 根据会话id修改数据
	 */
	public void updateChatMemoryByMemoryId(ChatMemoryEntity chatMemory);
	
	/**
	 * 根据会话id新增数据
	 */
	public void addChatMemoryByMemoryId(ChatMemoryEntity chatMemory);
	
	/**
	 * 根据会话id删除数据
	 */
	public void deleteChatMemoryByMemoryId(ChatMemoryEntity chatMemory);

}
