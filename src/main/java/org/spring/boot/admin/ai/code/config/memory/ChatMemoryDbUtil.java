package org.spring.boot.admin.ai.code.config.memory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.UserMessage;
import lombok.extern.slf4j.Slf4j;

/**
 * 数据库聊天记忆工具
 * 完全独立：数据库实体 ↔ LangChain4j ChatMessage 转换、读取、持久化
 * 底层ChatRequest手动调用使用，不依赖AiServices、不依赖ChatMemoryStore
 */
@Slf4j
@Component
public class ChatMemoryDbUtil {

    @Autowired
    private ChatMemoryService chatMemoryService;
    
    /**
     * 读取：官方反序列化，天然支持 ToolExecutionResultMessage / AiMessage(带工具调用)
     * 数据库必须按 create_time 升序返回，否则对话顺序会乱
     */
    public List<ChatMessage> loadChatMessageFromDb(String memoryId) throws Exception{
        ChatMemoryEntity query = new ChatMemoryEntity();
        query.setMemoryid(memoryId);
        // 注意：确保 service 里 ORDER BY create_time ASC（或 id ASC）
        List<ChatMemoryEntity> dbList = chatMemoryService.getChatMemoryByMemoryId(query);
        List<ChatMessage> msgList = new ArrayList<>();
        for (ChatMemoryEntity entity : dbList) {
            try {
                ChatMessage msg = ChatMessageDeserializer.messageFromJson(entity.getMessage());
                if (msg != null) msgList.add(msg);
            } catch (Exception e) {
                log.error("反序列化失败，跳过 entityId:{}", entity.getId(), e);
            }
        }
        return msgList;
    }
    
    /**
     * 保存任意一条 ChatMessage（USER / AI / SYSTEM / TOOL_EXECUTION_RESULT 通吃）
     * 以后加新消息类型，这里一行都不用改
     */
    public void saveChatMessageToDb(String memoryId, ChatMessage chatMessage) {
        String json = ChatMessageSerializer.messageToJson(chatMessage);
        ChatMemoryEntity mem = new ChatMemoryEntity();
        mem.setMemoryid(memoryId);
        mem.setType(chatMessage.type().name());      // USER / AI / SYSTEM / TOOL_EXECUTION_RESULT
        mem.setMessage(json);
        mem.setCreatetime(LocalDateTime.now());
        mem.setUpdatetime(LocalDateTime.now());
        chatMemoryService.addChatMemoryByMemoryId(mem);
    }
    
    

//    /**
//     * 数据库读出聊天记录
//     */
//    public List<ChatMessage> loadChatMessageFromDb(String memoryId) throws Exception{
//        ChatMemoryEntity query = new ChatMemoryEntity();
//        query.setMemoryid(memoryId);
//        List<ChatMemoryEntity> dbList = chatMemoryService.getChatMemoryByMemoryId(query);
//        List<ChatMessage> msgList = new ArrayList<>();
//        if (ObjectUtils.isEmpty(dbList)) {
//            return msgList;
//        }
//        for (ChatMemoryEntity entity : dbList) {
//            ChatMessage chatMessage = convertToLangChainChatMessage(entity);
//            if(chatMessage != null){
//                msgList.add(chatMessage);
//            }
//        }
//        return msgList;
//    }
//    
//    /**
//     * ChatMemoryEntity数据库实体 → langchain4j ChatMessage
//     * @param entity db实体
//     * @return ChatMessage / null解析失败返回null
//     */
//    public ChatMessage convertToLangChainChatMessage(ChatMemoryEntity entity) {
//        try {
//            String roleType = entity.getType();
//            String jsonContent = entity.getMessage();
//            JSONObject json = JSONObject.parseObject(jsonContent);
//
//            if ("USER".equalsIgnoreCase(roleType)) {
//                String userText = json.getJSONArray("contents").getJSONObject(0).getString("text");
//                return UserMessage.from(userText);
//            } else if ("AI".equalsIgnoreCase(roleType)) {
//                String aiText = json.getString("text");
//                return AiMessage.from(aiText);
//            }
//        } catch (Exception e) {
//            log.error("转换ChatMessage失败 entityId:{}", entity.getId(), e);
//        }
//        return null;
//    }
//
//    /**
//     * 保存一轮对话：用户消息 + AI回复消息入库
//     * @param memoryId memoryId
//     * @param userText 用户原始文本
//     * @param aiText AI返回原始文本
//     */
//    public void saveChatMemoryToDb(String memoryId, String userText, String aiText) {
//        String[] arr = memoryId.split("_");
//        if(arr.length < 2){
//            log.warn("memoryId格式异常，跳过保存 memoryId:{}", memoryId);
//            return;
//        }
//        String username = arr[0];
//        String chatsessionid = arr[1];
//
//        //保存用户消息
//        ChatMemoryEntity userMem = new ChatMemoryEntity();
//        userMem.setMemoryid(memoryId);
//        userMem.setType("USER");
//        JSONObject userJson = new JSONObject();
//        userJson.put("contents", List.of(JSONObject.of("text", userText)));
//        userMem.setMessage(JSON.toJSONString(userJson));
//        userMem.setUsername(username);
//        userMem.setChatsessionid(chatsessionid);
//        userMem.setCreatetime(LocalDateTime.now());
//        userMem.setUpdatetime(LocalDateTime.now());
//        chatMemoryService.addChatMemoryByMemoryId(userMem);
//
//        //保存AI消息
//        ChatMemoryEntity aiMem = new ChatMemoryEntity();
//        aiMem.setMemoryid(memoryId);
//        aiMem.setType("AI");
//        aiMem.setMessage(JSONObject.of("text", aiText).toJSONString());
//        aiMem.setUsername(username);
//        aiMem.setChatsessionid(chatsessionid);
//        aiMem.setCreatetime(LocalDateTime.now());
//        aiMem.setUpdatetime(LocalDateTime.now());
//        chatMemoryService.addChatMemoryByMemoryId(aiMem);
//    }

    
}
