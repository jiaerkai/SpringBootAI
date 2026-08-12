package org.spring.boot.admin.ai.code.utils;

import java.util.Date;

import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

@Component
public class FormatData {

	/**
	 * 格式化用户数据
	 */
	public JSONObject formatUser(ChatMemoryEntity chatMemory) {
		Integer id=chatMemory.getId();
		String type=chatMemory.getType();
		Date date=chatMemory.getCreatetime();
		String message=chatMemory.getMessage();
		JSONObject jsonObject=JSONObject.parseObject(message);
		JSONArray contents=jsonObject.getJSONArray("contents");
		JSONObject json=contents.getJSONObject(0);
//		JSONObject text=json.getJSONObject("text");
//		String content=text.getString("message");
		String content=json.getString("text");
		
		JSONObject messageObj=new JSONObject();
		messageObj.put("id", id);
		messageObj.put("role", "user");
		messageObj.put("content", content);
		messageObj.put("timestamp", date);
		return messageObj;
	}
	
	/**
	 * 格式化AI数据
	 */
	public JSONObject formatAI(ChatMemoryEntity chatMemory) {
		Integer id=chatMemory.getId();
		String type=chatMemory.getType();
		Date date=chatMemory.getCreatetime();
		String message=chatMemory.getMessage();
		JSONObject jsonObject=JSONObject.parseObject(message);
		String content=jsonObject.getString("text");
		
		JSONObject messageObj=new JSONObject();
		messageObj.put("id", id);
		messageObj.put("role", "assistant");
		messageObj.put("content", content);
		messageObj.put("timestamp", date);
		return messageObj;
	}
}
