package org.spring.boot.admin.ai.code.service.impl;

import java.util.List;

import org.spring.boot.admin.ai.code.aioutput.IntentionOutput;
import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantChatCommon;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantIntentionOutput;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantRegisterLost;
import org.spring.boot.admin.ai.code.aiservice.AIAssistantTitle;
import org.spring.boot.admin.ai.code.config.ai.AiConfig;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryConfig;
import org.spring.boot.admin.ai.code.entity.ChatMemoryEntity;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.AIChatService;
import org.spring.boot.admin.ai.code.service.ChatMemoryService;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import com.alibaba.fastjson2.JSONObject;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Slf4j
@Service
public class AIChatServiceImpl implements AIChatService{
	
    @Autowired
    private QwenChatModel qwenChatModel;
    @Autowired
    private QwenStreamingChatModel qwenStreamingChatModel;
    @Autowired
    private OpenAiChatModel openAiChatModel;
    @Autowired
    private OpenAiStreamingChatModel openAiStreamingChatModel;
    @Autowired
    private ChatMemoryConfig chatMemoryConfig;
    
    /**
     * 保存失物信息
     */
	@Autowired
	private LostRegisterService lostRegisterService;
	/**
	 * 会话
	 */
	@Autowired
	private ChatSessionSerivice chatSessionSerivice;
	/**
	 * 会话记忆
	 */
	@Autowired
	private ChatMemoryService chatMemoryService;

	/**
	 * 调用大模型会话
	 */
	public Flux<String> chatStream(String data){
		try {
			JSONObject dataObj=JSONObject.parseObject(data);
			String model=dataObj.getString("model");
			String message=dataObj.getString("message");
			Integer sessionid=dataObj.getInteger("sessionid");
			
			//根据会话id获取会话详细
			ChatSessionEntity chatSessionEntity=new ChatSessionEntity();
			chatSessionEntity.setId(sessionid);
			ChatSessionEntity chatSession=chatSessionSerivice.getSessionById(chatSessionEntity);
			
			//获取memoryId
			String memoryid=chatSession.getMemoryid();
			
			//用户意图
			String historyContext = buildHistoryContext(memoryid);
//			IntentionOutput intentionOutput=intentionOutput(historyContext,message);
			AIAssistantIntentionOutput intentionAssistant = buildIntentionAssistant(model);
			IntentionOutput intentionOutput = intentionAssistant.intentionOutput(historyContext, message);
			log.info("意图为：{}",intentionOutput);
			
			/**
			 * 返回结果
			 */
			Flux<String> resultFlux = null;
			
			switch (intentionOutput.getIntention()) {
			case 1:
				// 1、丢失信息登记：同步解析表单+入库，然后流式返回对话
//                LostRegisterOutPut lostRegisterOutPut = parseLostRegisterForm(memoryid,message);
                AIAssistantRegisterLost registerAssistant = buildRegisterLostAssistant(model);
                LostRegisterOutPut lostRegisterOutPut = registerAssistant.registerLost(memoryid, message);
				// 保存失物信息
				saveLostRegister(lostRegisterOutPut);
//                resultFlux = aiAssistantRegisterLostStream.registerLostStream(memoryid, message);
				
				String replyText = lostRegisterOutPut.getOutput();
				resultFlux = Flux.just(replyText);
				break;
			case 2:
				//找到失物登记
				break;
			case 3:
				//失误查询
				break;
			default:
				//其他
//				resultFlux=aiAssistantChatCommon.commonChat(memoryid, message);
				AIAssistantChatCommon chatCommon = buildChatCommonAssistant(model);
				resultFlux = chatCommon.commonChat(memoryid, message);
				break;
			}
			
			//更新会话标题
			if(!ObjectUtils.isEmpty(historyContext)) {
				String title=chatSession.getLabel();
				if (ObjectUtils.isEmpty(title)) {
//					TitleOutput titleOutput=AIAssistantTitle(historyContext);
					AIAssistantTitle titleAssistant = buildTitleAssistant(model);
					TitleOutput titleOutput = titleAssistant.title(historyContext);
					chatSession.setLabel(titleOutput.getTitle());
					chatSessionSerivice.updateSessionTitle(chatSession);
				}
			}
			
			return resultFlux;
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return null;
		}
	}
	
//	/**
//	 * 意图识别
//	 */
//	private IntentionOutput intentionOutput(String historyContext,String message) {
//		IntentionOutput intentionOutput=aiAssistantIntentionOutput.intentionOutput(historyContext,message);
//		return intentionOutput;
//	}
//	
//	
//	/**
//     * 同步解析失物登记表单结构（仅用来提取字段做入库）
//     */
//    private LostRegisterOutPut parseLostRegisterForm(String memoryid,String message) {
//        return aiAssistantRegisterLost.registerLost(memoryid,message);
//    }
//    
//    
//	/**
//	 * 主题总结
//	 */
//	private TitleOutput AIAssistantTitle(String historyContext) {
//		TitleOutput titleOutput=aiAssistantTitle.title(historyContext);
//		return titleOutput;
//	}
	
	/**
     * 构建历史对话上下文（LangChain4j原生组件实现，无ChatMessageFormatter）
     * 1. 从数据库查询该会话全部历史聊天记录
     * 2. 数据库实体转为LangChain4j标准ChatMessage
     * 3. MessageWindowChatMemory滑动窗口截断历史消息（限制最大消息数，防止上下文超长）
     * 4. 标准化拼接对话文本
     *
     * @param memoryId 会话记忆唯一标识
     * @return 格式化完成的历史对话字符串
     */
    private String buildHistoryContext(String memoryId) {
    	
    	try {
			ChatMemoryEntity chatMemoryEntity=new ChatMemoryEntity();
			chatMemoryEntity.setMemoryid(memoryId);
			
			List<ChatMemoryEntity> dbHistoryList = chatMemoryService.getChatMemoryByMemoryId(chatMemoryEntity);
			if (dbHistoryList == null || dbHistoryList.isEmpty()) {
			    return "";
			}

			// LangChain4j官方滑动窗口记忆，保留最近16条消息（8轮问答）
			MessageWindowChatMemory windowChatMemory = MessageWindowChatMemory.builder()
			        .maxMessages(16)
			        .build();

			// 将数据库聊天记录写入滑动记忆
			for (ChatMemoryEntity entity : dbHistoryList) {
			    ChatMessage chatMessage = convertToLangChainChatMessage(entity);
			    windowChatMemory.add(chatMessage);
			}

			// 获取截断后的消息列表，格式化对话文本 
			List<ChatMessage> finalMessageList = windowChatMemory.messages();
			return formatChatMessageList(finalMessageList);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return null;
		}
    }

    /**
     * 数据库ChatMemoryEntity → LangChain4j标准ChatMessage
     * 统一消息结构转换逻辑
     */
    private ChatMessage convertToLangChainChatMessage(ChatMemoryEntity entity) {
        String roleType = entity.getType();
        String jsonContent = entity.getMessage();
        JSONObject json = JSONObject.parseObject(jsonContent);

        if ("USER".equalsIgnoreCase(roleType)) {
            // 用户消息存储结构：contents[0].text
            String userText = json.getJSONArray("contents").getJSONObject(0).getString("text");
            return UserMessage.from(userText);
        } else if ("AI".equalsIgnoreCase(roleType)) {
            // AI回复存储结构：直接text字段
            String aiText = json.getString("text");
            return AiMessage.from(aiText);
        }
        // 未知角色兜底空消息
        return UserMessage.from("");
    }

    /**
     * 替代ChatMessageFormatter，基于LangChain4j原生消息类型格式化对话文本
     * 依靠 instanceof 判断角色，不硬编码业务角色文字
     *
     * @param messageList LangChain标准消息集合
     * @return 拼接完成的对话上下文
     */
    private String formatChatMessageList(List<ChatMessage> messageList) {
        if (messageList == null || messageList.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String lineSeparator = System.lineSeparator();
        for (ChatMessage message : messageList) {
            if (message instanceof UserMessage userMsg) {
                sb.append("User: ").append(userMsg.singleText()).append(lineSeparator);
            } else if (message instanceof AiMessage aiMsg) {
                sb.append("Ai: ").append(aiMsg.text()).append(lineSeparator);
            }
        }
        // 移除末尾多余换行符
        if (sb.length() > 0) {
            sb.setLength(sb.length() - lineSeparator.length());
        }
        return sb.toString();
    }
	
	
    
    /**
     * 失物登记入库逻辑拆分（精简异常处理）
     */
    private void saveLostRegister(LostRegisterOutPut lostRegisterOutPut) {
        if(lostRegisterOutPut == null){
            return;
        }
        log.info("失物登记解析结果:{}",lostRegisterOutPut);
        try {
            if (lostRegisterOutPut.getCompleted()) {
                LostRegisterEntity lostRegisterEntity=new LostRegisterEntity();
                lostRegisterEntity.setUsername(lostRegisterOutPut.getUsername());
                lostRegisterEntity.setPhone(lostRegisterOutPut.getPhone());
                lostRegisterEntity.setLostname(lostRegisterOutPut.getLostname());
                lostRegisterEntity.setLosttype(lostRegisterOutPut.getLosttype());
                lostRegisterService.add(lostRegisterEntity);
                log.info("失物登记信息入库成功");
            }
        } catch (Exception e) {
            log.error("失物登记数据库入库失败",e);
        }
    }
    
    
    /**
     * 根据前端modelCode获取【同步模型】
     * 1=通义千问  2=DeepSeek
     */
    private ChatModel getSyncChatModel(String modelCode) {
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
    private StreamingChatModel getStreamChatModel(String modelCode) {
        if ("1".equals(modelCode)) {
            return qwenStreamingChatModel;
        } else if ("2".equals(modelCode)) {
            return openAiStreamingChatModel;
        }
        return openAiStreamingChatModel;
    }

    // ==========动态构建各个AiService代理 ==========
    /**
     * 意图
     */
    private AIAssistantIntentionOutput buildIntentionAssistant(String modelCode) {
        ChatModel model = getSyncChatModel(modelCode);
        return AiServices.builder(AIAssistantIntentionOutput.class)
                .chatModel(model)
                .build();
    }

    /**
     * 标题
     */
    private AIAssistantTitle buildTitleAssistant(String modelCode) {
        ChatModel model = getSyncChatModel(modelCode);
        return AiServices.builder(AIAssistantTitle.class)
                .chatModel(model)
                .build();
    }

    /**
     * 失物登记
     */
    private AIAssistantRegisterLost buildRegisterLostAssistant(String modelCode) {
        ChatModel model = getSyncChatModel(modelCode);
        return AiServices.builder(AIAssistantRegisterLost.class)
                .chatModel(model)
                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
                .build();
    }

    /**
     * 闲聊
     */
    private AIAssistantChatCommon buildChatCommonAssistant(String modelCode) {
        StreamingChatModel streamModel = getStreamChatModel(modelCode);
        return AiServices.builder(AIAssistantChatCommon.class)
                .streamingChatModel(streamModel)
                .chatMemoryProvider(chatMemoryConfig.chatMemoryMysqlProvider())
                .build();
    }
}
