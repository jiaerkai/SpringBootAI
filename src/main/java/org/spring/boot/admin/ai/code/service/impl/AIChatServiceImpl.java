package org.spring.boot.admin.ai.code.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.spring.boot.admin.ai.code.aioutput.IntentionOutput;
import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
import org.spring.boot.admin.ai.code.config.ai.AiLowLevelChatUtil;
import org.spring.boot.admin.ai.code.config.ai.AiModelProvider;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryDbUtil;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.AIChatService;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import com.alibaba.fastjson2.JSONObject;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Slf4j
@Service
public class AIChatServiceImpl implements AIChatService {

    private final LostRegisterService lostRegisterService;
    private final ChatSessionSerivice chatSessionSerivice;
    private final AiModelProvider aiModelProvider;
    private final AiLowLevelChatUtil aiLowLevelChatUtil;
    private final ChatMemoryDbUtil chatMemoryDbUtil;

    public AIChatServiceImpl(LostRegisterService lostRegisterService, ChatSessionSerivice chatSessionSerivice,
			AiModelProvider aiModelProvider, AiLowLevelChatUtil aiLowLevelChatUtil, ChatMemoryDbUtil chatMemoryDbUtil) {
		this.lostRegisterService = lostRegisterService;
		this.chatSessionSerivice = chatSessionSerivice;
		this.aiModelProvider = aiModelProvider;
		this.aiLowLevelChatUtil = aiLowLevelChatUtil;
		this.chatMemoryDbUtil = chatMemoryDbUtil;
	}

	@Override
    public Flux<String> chatStream(String data) {
        long t0 = System.currentTimeMillis();
        try {
            JSONObject dataObj = JSONObject.parseObject(data);
            String modelCode = dataObj.getString("model");
            String message = dataObj.getString("message");
            String username = dataObj.getString("username");
            Integer sessionid = dataObj.getInteger("sessionid");

            // 1. 工厂按 code 取模型策略；非法模型直接返回友好提示，不静默回退
            LLMService llmService;
            try {
                llmService = aiModelProvider.getService(modelCode);
            } catch (IllegalArgumentException ex) {
                log.warn("非法模型编码: {}", modelCode);
                return Flux.just("所选模型不可用，请重新选择");
            }
            long t1 = System.currentTimeMillis();

            // 2. 查会话，取 memoryid
            ChatSessionEntity chatSessionEntity = new ChatSessionEntity();
            chatSessionEntity.setId(sessionid);
            ChatSessionEntity chatSession = chatSessionSerivice.getSessionById(chatSessionEntity);
            String memoryid = chatSession.getMemoryid();
            long t2 = System.currentTimeMillis();

            // 3. 读取历史并截 16 条窗口
            List<ChatMessage> dbHistoryList = chatMemoryDbUtil.loadChatMessageFromDb(memoryid, username);
            MessageWindowChatMemory windowChatMemory = MessageWindowChatMemory.builder()
                    .maxMessages(16)
                    .build();
            dbHistoryList.forEach(windowChatMemory::add);
            List<ChatMessage> historyMsgList = windowChatMemory.messages();
            long t3 = System.currentTimeMillis();

            // 4. 意图识别（同步阻塞模型调用，首字前主要耗时段）
            IntentionOutput intentionOutput = aiLowLevelChatUtil.callIntention(llmService, historyMsgList, message);
            log.info("意图为：{}", intentionOutput);
            long t4 = System.currentTimeMillis();

            Flux<String> resultFlux;
            String finalAiReply;

            switch (intentionOutput.getIntention()) {
                case 1: {
                    // 失物登记：结构化抽取 + 入库（第二次同步模型调用）
                    LostRegisterOutPut lostRegisterOutPut = aiLowLevelChatUtil.callLostRegister(llmService, historyMsgList, message);
                    saveLostRegister(lostRegisterOutPut);
                    finalAiReply = lostRegisterOutPut.getOutput();
                    resultFlux = Flux.just(finalAiReply);

                    UserMessage userMsg = UserMessage.from(message);
                    AiMessage aiMsg = AiMessage.from(finalAiReply);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), userMsg);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), aiMsg);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    long t5 = System.currentTimeMillis();
                    log.info("[耗时] 解析参数/取模型={}ms, 查会话={}ms, 读历史={}ms, 意图识别={}ms, 失物登记={}ms, 业务段总计={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3, t5 - t4, t5 - t0);
                    break;
                }
                case 2: {
                    finalAiReply = "暂未实现找到失物登记";
                    resultFlux = Flux.just(finalAiReply);
                    UserMessage userMsg = UserMessage.from(message);
                    AiMessage aiMsg = AiMessage.from(finalAiReply);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), userMsg);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), aiMsg);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    long t5 = System.currentTimeMillis();
                    log.info("[耗时] 解析参数/取模型={}ms, 查会话={}ms, 读历史={}ms, 意图识别={}ms, 业务段总计={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3, t5 - t0);
                    break;
                }
                case 3: {
                    finalAiReply = "暂未实现失物查询";
                    resultFlux = Flux.just(finalAiReply);
                    UserMessage userMsg = UserMessage.from(message);
                    AiMessage aiMsg = AiMessage.from(finalAiReply);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), userMsg);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), aiMsg);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    long t5 = System.currentTimeMillis();
                    log.info("[耗时] 解析参数/取模型={}ms, 查会话={}ms, 读历史={}ms, 意图识别={}ms, 业务段总计={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3, t5 - t0);
                    break;
                }
                default: {
                    // 闲聊流式：记忆与标题在流完成后保存
                    long t5 = System.currentTimeMillis();
                    log.info("[耗时] 解析参数/取模型={}ms, 查会话={}ms, 读历史={}ms, 意图识别={}ms, 进入流式前总计={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3, t5 - t0);

                    StringBuilder aiFullBuffer = new StringBuilder();
                    resultFlux = aiLowLevelChatUtil.callChatStream(llmService, historyMsgList, message, aiFullBuffer)
                            .doOnComplete(() -> {
                                long tEnd = System.currentTimeMillis();
                                log.info("[耗时] 闲聊流式整段返回={}ms, 会话总耗时={}ms", tEnd - t5, tEnd - t0);
                                String aiText = aiFullBuffer.toString();
                                if (!ObjectUtils.isEmpty(aiText)) {
                                    UserMessage userMsg = UserMessage.from(message);
                                    AiMessage aiMsg = AiMessage.from(aiText);
                                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), userMsg);
                                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, String.valueOf(sessionid), aiMsg);
                                }
                                tryGenTitle(chatSession, dbHistoryList, llmService);
                            })
                            .doOnError(e -> log.error("闲聊流式异常", e));
                    break;
                }
            }
            return resultFlux;
        } catch (Exception e) {
            log.error("对话异常", e);
            return Flux.just("系统异常");
        }
    }

    /**
     * 仅首次对话生成标题
     */
    private void tryGenTitle(ChatSessionEntity chatSession, List<ChatMessage> dbHistoryList, LLMService llmService) {
        if (!ObjectUtils.isEmpty(dbHistoryList) || !ObjectUtils.isEmpty(chatSession.getLabel())) {
            return;
        }
        try {
            TitleOutput titleOutput = aiLowLevelChatUtil.callGenTitle(llmService, dbHistoryList);
            chatSession.setLabel(titleOutput.getTitle());
            chatSessionSerivice.updateSessionTitle(chatSession);
        } catch (Exception e) {
            log.error("生成会话标题失败", e);
        }
    }

    private void saveLostRegister(LostRegisterOutPut lostRegisterOutPut) {
        if (lostRegisterOutPut == null) {
            return;
        }
        log.info("失物登记解析结果:{}", lostRegisterOutPut);
        try {
            if (Boolean.TRUE.equals(lostRegisterOutPut.getCompleted())) {
                LostRegisterEntity lostRegisterEntity = new LostRegisterEntity();
                lostRegisterEntity.setUsername(lostRegisterOutPut.getUsername());
                lostRegisterEntity.setPhone(lostRegisterOutPut.getPhone());
                lostRegisterEntity.setLostname(lostRegisterOutPut.getLostname());
                lostRegisterEntity.setLosttype(lostRegisterOutPut.getLosttype());
                lostRegisterEntity.setTime(LocalDateTime.now());
                lostRegisterService.add(lostRegisterEntity);
                log.info("失物登记信息入库成功");
            }
        } catch (Exception e) {
            log.error("失物登记数据库入库失败", e);
        }
    }
}
