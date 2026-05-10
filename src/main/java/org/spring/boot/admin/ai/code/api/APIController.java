package org.spring.boot.admin.ai.code.api;

import java.util.List;

import org.spring.boot.admin.ai.code.chatmemory.SeparateMySqlAssistant;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.spring.boot.admin.ai.code.tasktools.TaskAIService;
import org.spring.boot.admin.ai.code.tasktools.TaskInfo;
import org.spring.boot.admin.ai.code.utils.FormatData;
import org.spring.boot.admin.ai.code.utils.ResponseResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequestMapping("/api")
public class APIController {
	@Autowired
	private FormatData formatData;
	@Autowired
	private SeparateMySqlAssistant separateMySqlAssistant;
	@Autowired
	private TaskAIService taskAIService;
	@Autowired
	private ChatMemoryService chatMemoryService;
	
//	@PostMapping("/chat/send")
//	public ResponseResult send(String data){
//		String answer=separateMySqlAssistant.chat(1, data);
//		log.info("answer:{}",answer);
//		return ResponseResult.SUCCESS().setData(answer);
//	}
	
	
	@PostMapping("/chat/send")
	public ResponseResult send(String data){
		String answer=taskAIService.extractTasks(1, data);
		log.info("answer:{}",answer);
		return ResponseResult.SUCCESS().setData(answer);
	}
	
//	@PostMapping("/chat/send")
//	public Flux<String> send(String data){
//		Flux<String> answer=taskAIService.extractTasks(1, data);
//		log.info("answer:{}",answer);
//		return answer;
//	}
	
	/**
	 * 聊天历史
	 */
	@PostMapping("/chat/getChatHistory")
	public ResponseResult getChatHistory() {
		try {
			ChatMemoryEntity chatMemory=new ChatMemoryEntity();
			chatMemory.setUserid(1);
			List<ChatMemoryEntity> chatMemoryList=chatMemoryService.getChatMemoryByMemoryId(chatMemory);
			
			JSONArray jsonArray=new JSONArray();
			for (ChatMemoryEntity chatMemoryEntity : chatMemoryList) {
				String type=chatMemoryEntity.getType();
				
				if ("USER".equals(type)) {
					JSONObject msg=formatData.formatUser(chatMemoryEntity);
					jsonArray.add(msg);
				}
				if ("AI".equals(type)) {
//					JSONObject msg=formatData.formatAI(chatMemoryEntity);
//					jsonArray.add(msg);
					
					JSONObject msg = JSON.parseObject(chatMemoryEntity.getMessage());
				    if (msg.containsKey("toolExecutionRequests") && msg.getJSONArray("toolExecutionRequests").isEmpty()) {
				    	JSONObject resultMeg=formatData.formatAI(chatMemoryEntity);
				        jsonArray.add(resultMeg);
				    }
				}
			}
			
			return ResponseResult.SUCCESS().setData(jsonArray);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return ResponseResult.FAILED();
		}
	}

}
