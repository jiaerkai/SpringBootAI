package org.spring.boot.admin.ai.code.config.memory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.UserMessage;
import lombok.extern.slf4j.Slf4j;

/**
 * 数据库聊天记忆工具
 * 数据库实体 ↔ LangChain4j ChatMessage 转换、读取、持久化
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class ChatMemoryDbUtil {

    private final ChatMemoryService chatMemoryService;
    
    public ChatMemoryDbUtil(ChatMemoryService chatMemoryService) {
		this.chatMemoryService = chatMemoryService;
	}

	/**
     * 读取历史消息（按用户 + memoryid，按 createtime 升序）
     */
    public List<ChatMessage> loadChatMessageFromDb(String memoryId, String username) throws Exception {
        ChatMemoryEntity query = new ChatMemoryEntity();
        query.setMemoryid(memoryId);
        query.setUsername(username);
        List<ChatMemoryEntity> dbList = chatMemoryService.getChatMemoryByMemoryId(query);
        List<ChatMessage> msgList = new ArrayList<>();
        for (ChatMemoryEntity entity : dbList) {
            try {
                ChatMessage msg = ChatMessageDeserializer.messageFromJson(entity.getMessage());
                if (msg != null) {
                    msgList.add(msg);
                }
            } catch (Exception e) {
                log.error("反序列化失败，跳过 entityId:{}", entity.getId(), e);
            }
        }
        return msgList;
    }

    /**
     * 保存任意一条 ChatMessage（USER / AI / SYSTEM / TOOL_EXECUTION_RESULT）
     *
     * @param memoryId     复合会话标识
     * @param username     用户名
     * @param chatSessionId 前端会话id
     * @param chatMessage  消息
     */
    public void saveChatMessageToDb(String memoryId, String username, String chatSessionId, ChatMessage chatMessage) {
        String json = ChatMessageSerializer.messageToJson(chatMessage);
        ChatMemoryEntity mem = new ChatMemoryEntity();
        mem.setMemoryid(memoryId);
        mem.setUsername(username);
        mem.setChatsessionid(chatSessionId);
        mem.setType(chatMessage.type().name());
        mem.setMessage(json);
        mem.setCreatetime(LocalDateTime.now());
        mem.setUpdatetime(LocalDateTime.now());
        chatMemoryService.addChatMemoryByMemoryId(mem);
    }
}
