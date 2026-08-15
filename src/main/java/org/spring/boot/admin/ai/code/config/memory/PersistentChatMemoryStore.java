package org.spring.boot.admin.ai.code.config.memory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.ChatMessageType;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;

/**
 * 保存聊天记录
 * 
 * 作者：贾二凯
 */
@Service
public class PersistentChatMemoryStore implements ChatMemoryStore{
	@Autowired
	private ChatMemoryService chatMemoryService;
	// 正则匹配LangChain4j自动追加的结构化JSON格式说明前缀

	@Override
	public List<ChatMessage> getMessages(Object memoryId) {
		
		try {
			//用户id为空则返回空列表
			if (ObjectUtils.isEmpty(memoryId)) {
				return Collections.emptyList();
			}
			
			String fullMemoryId = String.valueOf(memoryId);
			
			//根据用户查询历史记忆
			ChatMemoryEntity chatMemory=new ChatMemoryEntity();
			chatMemory.setMemoryid(fullMemoryId);
			// 优先用复合memoryId精准查询单会话历史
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

//			ChatMessage lastMsg = messages.get(messages.size() - 1);
			ChatMessage lastMsg = messages.getLast();
            ChatMessageType chatMessageType=lastMsg.type();
            String typeName=chatMessageType.name();
            
            String fullMemoryId = String.valueOf(memoryId);
            String[] arr=fullMemoryId.split("_");
            String username = arr[0];
            String chatsessionid = arr.length>1 ? arr[1] : "default";
            
         // ==========核心清洗逻辑==========
            String cleanContent = "";
            if(lastMsg instanceof UserMessage userMsg){
                // 用户消息：移除尾部自动拼接的JSON格式指令，只保留用户原话
                String rawText = userMsg.singleText();
                cleanContent = extractUserText(rawText);
//                cleanContent = JSON_FORMAT_PATTERN.matcher(rawText).replaceAll("").trim();
                // 重新构造纯净UserMessage序列化入库（覆盖脏消息）
                lastMsg = UserMessage.from(cleanContent);
            }else if(lastMsg instanceof AiMessage aiMsg){
                // AI消息：解析AI返回的JSON，只取出output对话文本存入记忆
                String rawAiText = aiMsg.text();
                try {
                    JSONObject jsonObj = JSON.parseObject(rawAiText);
                    if(jsonObj.containsKey("output")){
                        cleanContent = jsonObj.getString("output");
                        lastMsg = AiMessage.from(cleanContent);
                    }else{
                        cleanContent = rawAiText;
                    }
                }catch (Exception jsonErr){
                    // 非结构化JSON回复，直接使用原文
                    cleanContent = rawAiText;
                }
            }
            // =================================
			
			//根据用户查询历史记忆
			ChatMemoryEntity chatMemory=new ChatMemoryEntity();
			chatMemory.setMemoryid(fullMemoryId);
			chatMemory.setUsername(username);
			chatMemory.setChatsessionid(chatsessionid);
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
		chatMemory.setUsername(String.valueOf(memoryId));
		chatMemoryService.deleteChatMemoryByMemoryId(chatMemory);
	}
	
	
	/**
	 * 从用户消息中提取纯净文本
	 * 支持两种格式：
	 * 1. 标准 LangChain4j 序列化格式：{"contents":[{"text":"...","type":"TEXT"}],"type":"USER"}
	 * 2. 前端富文本 JSON：{"html":"...","text":"忙什么呢","mention":[],...}
	 */
	private String extractUserText(String raw) {
	    if (raw == null) return "";
	    try {
	        JSONObject json = JSON.parseObject(raw);
	        // 优先取顶层 text 字段（前端富文本）
	        if (json.containsKey("text")) {
	            return json.getString("text");
	        }
	        // 否则尝试取 contents 数组中的第一个文本
	        if (json.containsKey("contents")) {
	            List<JSONObject> contents = json.getList("contents", JSONObject.class);
	            if (contents != null && !contents.isEmpty()) {
	                for (JSONObject content : contents) {
	                    if ("TEXT".equalsIgnoreCase(content.getString("type"))) {
	                        String text = content.getString("text");
	                        if (text != null) return text;
	                    }
	                }
	            }
	        }
	        // 兜底：如果上面都没匹配，直接返回原始字符串（可能只是普通文本）
	        return raw;
	    } catch (Exception e) {
	        // 不是 JSON，直接返回原始内容
	        return raw;
	    }
	}

}
