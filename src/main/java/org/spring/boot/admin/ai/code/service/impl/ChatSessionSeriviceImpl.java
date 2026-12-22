package org.spring.boot.admin.ai.code.service.impl;

import java.util.List;

import org.spring.boot.admin.ai.code.dao.ChatMemoryDao;
import org.spring.boot.admin.ai.code.dao.ChatSessionDao;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class ChatSessionSeriviceImpl implements ChatSessionSerivice {

    private final ChatSessionDao chatSessionDao;
    private final ChatMemoryDao chatMemoryDao;

    public ChatSessionSeriviceImpl(ChatSessionDao chatSessionDao, ChatMemoryDao chatMemoryDao) {
		this.chatSessionDao = chatSessionDao;
		this.chatMemoryDao = chatMemoryDao;
	}

	/** 添加会话 */
    public void addSession(ChatSessionEntity chatSession) throws Exception {
        chatSessionDao.addSession(chatSession);
    }

    /** 删除会话（同时删除记忆） */
    public void deleteSession(ChatSessionEntity chatSession) throws Exception {
        chatSessionDao.deleteSession(chatSession);
        ChatMemoryEntity chatMemoryEntity = new ChatMemoryEntity();
        chatMemoryEntity.setMemoryid(chatSession.getMemoryid());
        chatMemoryDao.deleteChatMemoryByMemoryId(chatMemoryEntity);
    }

    /** 更新会话标题 */
    public void updateSessionTitle(ChatSessionEntity chatSession) throws Exception {
        chatSessionDao.updateSessionTitle(chatSession);
    }

    /** 根据会话id获取会话详细 */
    public ChatSessionEntity getSessionById(ChatSessionEntity chatSession) throws Exception {
        return chatSessionDao.getSessionById(chatSession);
    }

    /** 按条件获取会话列表 */
    public List<ChatSessionEntity> getSession(ChatSessionEntity query) throws Exception {
        return chatSessionDao.getSession(query);
    }
}
