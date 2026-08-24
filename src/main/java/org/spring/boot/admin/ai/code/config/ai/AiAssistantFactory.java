package org.spring.boot.admin.ai.code.config.ai;

<<<<<<< HEAD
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
=======
import org.spring.boot.admin.ai.code.aiservice.AIAssistantChatCommon;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantIntentionOutput;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantRegisterLost;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantTitle;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.service.AiServices;

@Component
public class AiAssistantFactory {

	@Autowired
	@Qualifier("qwenChatModel")
    private OpenAiChatModel qwenChatModel;
    @Autowired
    @Qualifier("qwenStreamingChatModel")
    private OpenAiStreamingChatModel qwenStreamingChatModel;
    @Autowired
    @Qualifier("openAiChatModel")
    private OpenAiChatModel openAiChatModel;
    @Autowired
    @Qualifier("openAiStreamingChatModel")
    private OpenAiStreamingChatModel openAiStreamingChatModel;
	@Autowired
    private ChatMemoryConfig chatMemoryConfig;

    /**
     * 构建意图识别Assistant
     */
    public AIAssistantIntentionOutput buildIntentionAssistant(ChatModel model) {
        return AiServices.builder(AIAssistantIntentionOutput.class)
                .chatModel(model)
                .build();
    }

    /**
     * 构建会话标题生成Assistant
     */
    public AIAssistantTitle buildTitleAssistant(ChatModel model) {
        return AiServices.builder(AIAssistantTitle.class)
                .chatModel(model)
                .build();
    }

    /**
     * 构建失物登记表单解析Assistant
     */
    public AIAssistantRegisterLost buildRegisterLostAssistant(ChatModel model) {
        return AiServices.builder(AIAssistantRegisterLost.class)
                .chatModel(model)
                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
                .build();
    }

    /**
     * 构建普通流式对话Assistant
     */
    public AIAssistantChatCommon buildChatCommonAssistant(StreamingChatModel streamModel) {
        return AiServices.builder(AIAssistantChatCommon.class)
                .streamingChatModel(streamModel)
                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
                .build();
    }
    
    /**
     * 根据前端modelCode获取【同步模型】
     * 1=通义千问  2=DeepSeek
     */
    public ChatModel getSyncChatModel(String modelCode) {
        if ("1".equals(modelCode)) {
            return qwenChatModel;
        } else if ("2".equals(modelCode)) {
            return openAiChatModel;
        }
        // 默认兜底 DeepSeek
        return openAiChatModel;
    }

    /**
     * 根据前端modelCode获取【流式模型】
     */
    public StreamingChatModel getStreamChatModel(String modelCode) {
        if ("1".equals(modelCode)) {
            return qwenStreamingChatModel;
        } else if ("2".equals(modelCode)) {
            return openAiStreamingChatModel;
        }
        return openAiStreamingChatModel;
    }
>>>>>>> refs/heads/dev
}
