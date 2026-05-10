package org.spring.boot.admin.ai.code.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;

import dev.langchain4j.data.message.ChatMessage;

@Mapper
public interface ChatMemoryDao {
	
	/**
	 * 根据用户id查询消息
	 */
	public List<ChatMemoryEntity> getChatMemoryByMemoryId(ChatMemoryEntity chatMemory) throws Exception;
	
	/**
	 * 根据用户id修改数据
	 */
	public void updateChatMemoryByMemoryId(ChatMemoryEntity chatMemory);
	
	/**
	 * 根据用户id新增数据
	 */
	public void addChatMemoryByMemoryId(ChatMemoryEntity chatMemory);
	
	/**
	 * 根据用户id删除数据
	 */
	public void deleteChatMemoryByMemoryId(ChatMemoryEntity chatMemory);

}
