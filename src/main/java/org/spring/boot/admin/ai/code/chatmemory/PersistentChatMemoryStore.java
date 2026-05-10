package org.spring.boot.admin.ai.code.chatmemory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.ChatMessageType;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;

@Service
public class PersistentChatMemoryStore implements ChatMemoryStore{
	@Autowired
	private ChatMemoryService chatMemoryService;

	@Override
	public List<ChatMessage> getMessages(Object memoryId) {
		
		try {
			//用户id为空则返回空列表
			if (ObjectUtils.isEmpty(memoryId)) {
				return Collections.emptyList();
			}
			
			//根据用户查询历史记忆
			ChatMemoryEntity chatMemory=new ChatMemoryEntity();
			chatMemory.setUserid(Integer.valueOf(String.valueOf(memoryId)));
			List<ChatMemoryEntity> chatMemoryList=chatMemoryService.getChatMemoryByMemoryId(chatMemory);
			
			//如果历史记忆为空则返回空列表
			if (chatMemoryList == null || chatMemoryList.isEmpty()) {
			    return Collections.emptyList();
			}
			
			// 每条记录单独反序列化
            List<ChatMessage> messages = new ArrayList<>();
            for (ChatMemoryEntity e : chatMemoryList) {
                messages.add(ChatMessageDeserializer.messageFromJson(e.getMessage()));
            }
            return messages;
            
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return Collections.emptyList();
		}
	}

	@Override
	public void updateMessages(Object memoryId, List<ChatMessage> messages) {
		try {
			// TODO Auto-generated method stub
			
			if (messages == null || messages.isEmpty()) {
				return;
			}
			
			// 只取最后一条（最新消息）

			ChatMessage lastMsg = messages.get(messages.size() - 1);
            
            
            
            ChatMessageType chatMessageType=lastMsg.type();
            String typeName=chatMessageType.name();
			
			//根据用户查询历史记忆
			ChatMemoryEntity chatMemory=new ChatMemoryEntity();
			chatMemory.setUserid(Integer.valueOf(String.valueOf(memoryId)));
			chatMemory.setMessage(ChatMessageSerializer.messageToJson(lastMsg)); // 单条存储
			chatMemory.setType(typeName);
			chatMemory.setCreatetime(new Date());
			chatMemory.setUpdatetime(new Date());
			//保存
			chatMemoryService.addChatMemoryByMemoryId(chatMemory);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	@Override
	public void deleteMessages(Object memoryId) {
		// TODO Auto-generated method stub
		ChatMemoryEntity chatMemory=new ChatMemoryEntity();
		chatMemory.setUserid(Integer.valueOf(String.valueOf(memoryId)));
		chatMemoryService.deleteChatMemoryByMemoryId(chatMemory);
	}

}
