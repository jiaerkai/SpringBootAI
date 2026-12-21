package org.spring.boot.admin.ai.code.api;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.spring.boot.admin.ai.code.config.factory.LLMFactory;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.service.AIChatService;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.spring.boot.admin.ai.code.utils.ResponseResult;
import org.springframework.http.MediaType;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequestMapping("/ai")
public class AIController {
	
    private final ChatSessionSerivice chatSessionSerivice;
    private final ChatMemoryService chatMemoryService;
    private final AIChatService aiChatService;
    private final LLMFactory llmFactory;
    
	public AIController(ChatSessionSerivice chatSessionSerivice,ChatMemoryService chatMemoryService,AIChatService aiChatService,LLMFactory llmFactory) {
		this.chatSessionSerivice=chatSessionSerivice;
		this.chatMemoryService=chatMemoryService;
		this.aiChatService=aiChatService;
		this.llmFactory=llmFactory;
	}
    

    /**
     * ai对话（流式，POST + Body，避免 GET URL 长度与编码问题）
     */
    @PostMapping(value = "chat-stream", produces = MediaType.TEXT_PLAIN_VALUE + ";charset=utf-8")
    public Flux<String> chatStream(String data) {
        try {
            if (ObjectUtils.isEmpty(data)) {
                return Flux.just("请输入对话信息");
            }
            return aiChatService.chatStream(data);
        } catch (Exception e) {
            log.error("对话异常", e);
            return Flux.just("服务器异常");
        }
    }


    /**
     * 添加会话
     */
    @PostMapping("addChatSession")
    public ResponseResult addChatSession(String data) {
        try {
            JSONObject jsonObject = JSONObject.parseObject(data);
            String username = jsonObject.getString("username");
            String chatsessionid = jsonObject.getString("sessionid");
            String modelCode = jsonObject.getString("model");
            String memoryid = username + "_" + chatsessionid;

            ChatSessionEntity chatSession = new ChatSessionEntity();
            chatSession.setMemoryid(memoryid);
            chatSession.setUsername(username);
            chatSession.setModelCode(modelCode);
            chatSession.setDate(LocalDateTime.now());
            chatSessionSerivice.addSession(chatSession);
            return ResponseResult.SUCCESS("保存会话成功").setData(chatSession);
        } catch (Exception e) {
            log.error("保存会话失败", e);
            return ResponseResult.FAILED("保存会话失败");
        }
    }

    /**
     * 删除会话
     */
    @PostMapping("deleteChatSession")
    public ResponseResult deleteChatSession(String data) {
        try {
            JSONObject jsonObject = JSONObject.parseObject(data);
            Integer id = jsonObject.getInteger("id");
            ChatSessionEntity session = new ChatSessionEntity();
            session.setId(id);
            ChatSessionEntity chatSessionEntity = chatSessionSerivice.getSessionById(session);
            chatSessionSerivice.deleteSession(chatSessionEntity);
            return ResponseResult.SUCCESS("删除会话成功");
        } catch (Exception e) {
            log.error("删除会话失败", e);
            return ResponseResult.FAILED("删除会话失败");
        }
    }

    /**
     * 获取当前用户会话列表
     */
    @PostMapping("getChatSession")
    public ResponseResult getChatSession(String data) {
        try {
            JSONObject jsonObject = JSONObject.parseObject(data);
            String username = jsonObject.getString("username");

            ChatSessionEntity query = new ChatSessionEntity();
            query.setUsername(username);
            List<ChatSessionEntity> list = chatSessionSerivice.getSession(query);
            for (ChatSessionEntity item : list) {
                if (ObjectUtils.isEmpty(item.getLabel())) {
                    item.setLabel("新会话");
                }
            }
            return ResponseResult.SUCCESS("获取会话成功").setData(list);
        } catch (Exception e) {
            log.error("获取会话失败", e);
            return ResponseResult.FAILED("获取会话失败");
        }
    }

    /**
     * 根据会话id获取消息列表（按当前用户隔离）
     */
    @PostMapping("getChatSessionMessage")
    public ResponseResult getChatSessionMessage(String data) {
        try {
            JSONObject jsonObject = JSONObject.parseObject(data);
            String username = jsonObject.getString("username");
            Integer sessionid = jsonObject.getInteger("sessionid");

            ChatSessionEntity sessionQuery = new ChatSessionEntity();
            sessionQuery.setId(sessionid);
            sessionQuery.setUsername(username);
            ChatSessionEntity chatSessionEntity = chatSessionSerivice.getSessionById(sessionQuery);

            // 会话不存在或不属于当前用户，直接拒绝，避免越权读取他人历史
            if (chatSessionEntity == null) {
                return ResponseResult.FAILED("会话不存在或无权访问");
            }

            String memoryid = chatSessionEntity.getMemoryid();
            ChatMemoryEntity chatMemory = new ChatMemoryEntity();
            chatMemory.setMemoryid(memoryid);
            chatMemory.setUsername(username);
            List<ChatMemoryEntity> list = chatMemoryService.getChatMemoryByMemoryId(chatMemory);

            List<Map<String, Object>> maps = new ArrayList<>();
            for (ChatMemoryEntity message : list) {
                Integer mesageid = message.getId();
                String content = message.getMessage();
                String role = message.getType();

                Map<String, Object> map = new HashMap<>();
                if ("USER".equals(role)) {
                    JSONObject contentObj = JSONObject.parseObject(content);
                    JSONArray jsonArray = contentObj.getJSONArray("contents");
                    JSONObject object = jsonArray.getJSONObject(0);
                    String text = object.getString("text");
                    map.put("content", text);
                }
                if ("AI".equals(role)) {
                    JSONObject contentObj = JSONObject.parseObject(content);
                    String text = contentObj.getString("text");
                    map.put("content", text);
                }
                map.put("msgId", mesageid);
                map.put("role", role);
                maps.add(map);
            }

            // 附带该会话使用的模型编码，供前端回填下拉
            Map<String, Object> result = new HashMap<>();
            result.put("messages", maps);
            result.put("modelCode", chatSessionEntity.getModelCode());
            return ResponseResult.SUCCESS("获取会话成功").setData(result);
        } catch (Exception e) {
            log.error("获取会话消息失败", e);
            return ResponseResult.FAILED("获取会话失败");
        }
    }


    /**
     * 获取可选模型列表（供前端下拉渲染）
     */
    @PostMapping("getModelList")
    public ResponseResult getModelList() {
        List<Map<String, String>> models = llmFactory.allEnabled().stream()
                .map(s -> {
                    Map<String, String> item = new HashMap<>();
                    item.put("code", s.getCode());
                    item.put("name", s.getName());
                    return item;
                })
                .collect(Collectors.toList());
        return ResponseResult.SUCCESS("获取模型成功").setData(models);
    }
}
