package org.spring.boot.admin.ai.code.config.ai;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.spring.boot.admin.ai.code.aiservice.AIAssistantChatCommon;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantIntentionOutput;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantRegisterLost;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantTitle;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;

/**
 * AI助手代理工厂：根据modelCode动态获取对应大模型的AiService代理 缓存代理对象，避免每次请求重复创建
 */
@Service
public class AiAssistantFactory {

	@Autowired
	private AiModelProvider aiModelProvider;
	@Autowired
	private ChatMemoryConfig chatMemoryConfig;

	// 缓存key: modelCode + 接口Class全名，区分不同模型、不同助手
	private final Map<String, Object> assistantCache = new ConcurrentHashMap<>();

	/**
	 * 意图分析
	 */
	public AIAssistantIntentionOutput getIntentionAssistant(String modelCode) {
		// 生成key
		String cacheKey = buildKey(modelCode, AIAssistantIntentionOutput.class);
		// 先尝试从缓存获取
		Object cachedObj = assistantCache.get(cacheKey);
		AIAssistantIntentionOutput assistant;
		if (cachedObj == null) {
			// 缓存不存在，新建
			ChatModel syncModel = aiModelProvider.getSyncChatModel(modelCode);
			assistant = AiServices
					.builder(AIAssistantIntentionOutput.class)
					.chatModel(syncModel)
					.build();
			// 放入缓存
			assistantCache.put(cacheKey, assistant);
		} else {
			// 命中缓存，强制转换
			assistant = (AIAssistantIntentionOutput) cachedObj;
		}
		// 方法唯一出口
		return assistant;
	}

	/**
	 * 会话标题
	 */
	public AIAssistantTitle getTitleAssistant(String modelCode) {
		// 生成key
		String cacheKey = buildKey(modelCode, AIAssistantTitle.class);
		// 先尝试从缓存获取
		Object cachedObj = assistantCache.get(cacheKey);
		AIAssistantTitle assistant;
		if (cachedObj == null) {
			// 缓存不存在，新建
			ChatModel syncModel = aiModelProvider.getSyncChatModel(modelCode);
			assistant = AiServices
					.builder(AIAssistantTitle.class)
					.chatModel(syncModel)
					.build();
			// 放入缓存
			assistantCache.put(cacheKey, assistant);
		} else {
			// 命中缓存，强制转换
			assistant = (AIAssistantTitle) cachedObj;
		}
		return assistant;
	}

	/**
	 * 失物登记
	 */
	public AIAssistantRegisterLost getRegisterLostAssistant(String modelCode) {
		// 生成key
		String cacheKey = buildKey(modelCode, AIAssistantRegisterLost.class);
		// 先尝试从缓存获取
		Object cachedObj = assistantCache.get(cacheKey);
		AIAssistantRegisterLost assistant;
		if (cachedObj == null) {
			// 缓存不存在，新建
			ChatModel syncModel = aiModelProvider.getSyncChatModel(modelCode);
			assistant = AiServices
					.builder(AIAssistantRegisterLost.class)
					.chatModel(syncModel)
					.chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
					.build();
			// 放入缓存
			assistantCache.put(cacheKey, assistant);
		} else {
			// 命中缓存，强制转换
			assistant = (AIAssistantRegisterLost) cachedObj;
		}
		return assistant;
	}

	/**
	 * 闲聊
	 */
	public AIAssistantChatCommon getChatCommonAssistant(String modelCode) {
		// 生成key
		String cacheKey = buildKey(modelCode, AIAssistantChatCommon.class);
		// 先尝试从缓存获取
		Object cachedObj = assistantCache.get(cacheKey);
		AIAssistantChatCommon assistant;
		if (cachedObj == null) {
			// 缓存不存在，新建
			StreamingChatModel streamModel = aiModelProvider.getStreamChatModel(modelCode);
			assistant = AiServices
					.builder(AIAssistantChatCommon.class)
					.streamingChatModel(streamModel)
					.chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
					.build();
			// 放入缓存
			assistantCache.put(cacheKey, assistant);
		} else {
			// 命中缓存，强制转换
			assistant = (AIAssistantChatCommon) cachedObj;
		}
		return assistant;
	}

	// 构建缓存唯一键
	private String buildKey(String modelCode, Class<?> clazz) {
		return modelCode + ":" + clazz.getName();
	}

	// 提供清除缓存接口（可选，用于模型热更新场景）
	public void clearCache() {
		assistantCache.clear();
	}
}
