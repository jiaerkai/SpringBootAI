package org.spring.boot.admin.ai.code.config.memory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.springframework.stereotype.Component;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import lombok.extern.slf4j.Slf4j;

/**
 * 聊天记忆持久化与转换组件。
 *
 * <p>负责在数据库聊天记忆实体和 LangChain4j 的 {@link ChatMessage} 之间转换。
 * 本类只负责读取、反序列化和保存原始消息，不负责消息截断或窗口管理；
 * 最近 16 条的窗口逻辑位于对话编排层。</p>
 *
 * <p>数据库中保存的是完整历史，消息条数不会因为模型上下文窗口而被删除。</p>
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class ChatMemoryManager {

    private final ChatMemoryService chatMemoryService;

    public ChatMemoryManager(ChatMemoryService chatMemoryService) {
        this.chatMemoryService = chatMemoryService;
    }

    /**
     * 按 memoryId 和 username 查询历史消息，并反序列化为 ChatMessage。
     *
     * <p>查询顺序由 Mapper SQL 决定，当前业务约定按创建时间升序返回。
     * 单条消息 JSON 损坏时只跳过该条并记录日志，不影响其他历史消息加载。</p>
     *
     * @param memoryId 会话记忆标识
     * @param username 用户名
     * @return 可直接交给 LangChain4j 记忆组件使用的消息列表
     * @throws Exception 数据库查询或消息读取失败时向上抛出
     */
    public List<ChatMessage> loadChatMessageFromDb(
            String memoryId,
            String username
    ) throws Exception {
        ChatMemoryEntity query = new ChatMemoryEntity();
        query.setMemoryid(memoryId);
        query.setUsername(username);

        List<ChatMemoryEntity> dbList =
                chatMemoryService.getChatMemoryByMemoryId(query);

        List<ChatMessage> msgList = new ArrayList<>();

        for (ChatMemoryEntity entity : dbList) {
            try {
                ChatMessage msg = ChatMessageDeserializer
                        .messageFromJson(entity.getMessage());

                if (msg != null) {
                    msgList.add(msg);
                }
            } catch (Exception e) {
                log.error(
                        "反序列化失败，跳过 entityId:{}",
                        entity.getId(),
                        e
                );
            }
        }

        return msgList;
    }

    /**
     * 保存一条 LangChain4j 消息。
     *
     * <p>支持 USER、AI、SYSTEM、TOOL_EXECUTION_RESULT 等消息类型，
     * 具体类型通过 {@link ChatMessage#type()} 记录。</p>
     *
     * @param memoryId      会话记忆标识
     * @param username      用户名
     * @param chatSessionId 前端会话 ID
     * @param chatMessage   待保存的聊天消息
     */
    public void saveChatMessageToDb(
            String memoryId,
            String username,
            String chatSessionId,
            ChatMessage chatMessage
    ) {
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
