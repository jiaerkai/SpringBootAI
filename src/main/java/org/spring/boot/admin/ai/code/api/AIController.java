package org.spring.boot.admin.ai.code.api;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.service.AIChatService;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.spring.boot.admin.ai.code.utils.ResponseResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.GetMapping;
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
	@Autowired
	private ChatSessionSerivice chatSessionSerivice;
	@Autowired
	private ChatMemoryService chatMemoryService;
	@Autowired
	private AIChatService aiChatService;
	
	/**
	 * ai对话
	 */
	@GetMapping(value = "chat-stream",produces = MediaType.TEXT_PLAIN_VALUE+";charset=utf-8")
	public Flux<String> chatStream(String data) {
		try {
			log.info("data:{}",data);
			//判断数据是否为空
			if (ObjectUtils.isEmpty(data)) {
				return Flux.just("请输入传入对话信息");
			}
			Flux<String> result=aiChatService.chatStream(data);
			return result;
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return Flux.just("服务器异常");
		}
	}
	
	/**
	 * 添加会话
	 */
	@PostMapping("addChatSession")
	public ResponseResult addChatSession(String data) {
		try {
			log.info("data:{}",data);
			//判断数据是否为空
			if (ObjectUtils.isEmpty(data)) {
				return ResponseResult.FAILED("数据为空");
			}
			
			JSONObject jsonObject=JSONObject.parseObject(data);
			String username=jsonObject.getString("username");
			String chatsessionid=jsonObject.getString("sessionid");
			String memoryid=username+"_"+chatsessionid;
			
			ChatSessionEntity chatSession=new ChatSessionEntity();
			chatSession.setMemoryid(memoryid);
//			chatSession.setTitle("新会话");
			chatSession.setDate(LocalDateTime.now());
			chatSessionSerivice.addSession(chatSession);
			return ResponseResult.SUCCESS("保存会话成功").setData(chatSession);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return ResponseResult.FAILED("保存会话失败");
		}
	}
	
	/**
	 * 删除会话
	 */
	@PostMapping("deleteChatSession")
	public ResponseResult deleteChatSession(String data) {
		try {
			log.info("data:{}",data);
			//判断数据是否为空
			if (ObjectUtils.isEmpty(data)) {
				return ResponseResult.FAILED("数据为空");
			}
			JSONObject jsonObject=JSONObject.parseObject(data);
			Integer id=jsonObject.getInteger("id");
			//根据会话id获取会话详细
			ChatSessionEntity session=new ChatSessionEntity();
			session.setId(id);
			ChatSessionEntity chatSessionEntity=chatSessionSerivice.getSessionById(session);
			
			chatSessionSerivice.deleteSession(chatSessionEntity);
			return ResponseResult.SUCCESS("删除会话成功");
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return ResponseResult.FAILED("删除会话失败");
		}
	}
	
	/**
	 * 获取会话列表
	 */
	@PostMapping("getChatSession")
	public ResponseResult getChatSession(String data) {
		try {
			List<ChatSessionEntity> list=chatSessionSerivice.getSession();
			for (ChatSessionEntity chatSessionEntity:list) {
				String title=chatSessionEntity.getLabel();
				if (ObjectUtils.isEmpty(title)) {
					chatSessionEntity.setLabel("新会话");
				}
			}
			return ResponseResult.SUCCESS("获取会话成功").setData(list);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return ResponseResult.FAILED("获取会话失败");
		}
	}
	
	/**
	 * 根据会话id获取消息列表
	 */
	@PostMapping("getChatSessionMessage")
	public ResponseResult getChatSessionMessage(String data) {
		try {
			log.info("data:{}",data);
			//判断数据是否为空
			if (ObjectUtils.isEmpty(data)) {
				return ResponseResult.FAILED("数据为空");
			}
			
			JSONObject jsonObject=JSONObject.parseObject(data);
			Integer sessionid=jsonObject.getInteger("sessionid");
			
			//根据会话id获取会话详细
			ChatSessionEntity session=new ChatSessionEntity();
			session.setId(sessionid);
			ChatSessionEntity chatSessionEntity=chatSessionSerivice.getSessionById(session);
			
			//根据memoryid获取会话消息记录
			String memoryid=chatSessionEntity.getMemoryid();
			ChatMemoryEntity chatMemory=new ChatMemoryEntity();
			chatMemory.setMemoryid(memoryid);
			List<ChatMemoryEntity> list=chatMemoryService.getChatMemoryByMemoryId(chatMemory);
			
			//存储消息集合
			List<Map<String, Object>> maps=new ArrayList<Map<String, Object>>();
			for (ChatMemoryEntity message:list) {
				Integer mesageid=message.getId();
				String content=message.getMessage();
				String role=message.getType();
				
				//存储消息
				Map<String, Object> map=new HashMap<String, Object>();
				
				//判断用户消息
				if ("USER".equals(role)) {
					JSONObject contentObj=JSONObject.parseObject(content);
					JSONArray jsonArray=contentObj.getJSONArray("contents");
					JSONObject object=jsonArray.getJSONObject(0);
					String text=object.getString("text");
					map.put("content", text);
					
				}
				
				//判断模型返回消息
				if ("AI".equals(role)) {
					JSONObject contentObj=JSONObject.parseObject(content);
					String text=contentObj.getString("text");
					map.put("content", text);
				}
				
				map.put("msgId", mesageid);
				map.put("role", role);
				maps.add(map);
			}
			
			return ResponseResult.SUCCESS("获取会话成功").setData(maps);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return ResponseResult.FAILED("获取会话失败");
		}
	}
	
	

}
