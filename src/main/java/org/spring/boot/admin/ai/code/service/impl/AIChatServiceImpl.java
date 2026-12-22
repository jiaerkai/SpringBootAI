package org.spring.boot.admin.ai.code.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
import org.spring.boot.admin.ai.code.aioutput.ToolRouteOutput;
import org.spring.boot.admin.ai.code.config.ai.AiLowLevelChatUtil;
import org.spring.boot.admin.ai.code.config.factory.LLMFactory;
import org.spring.boot.admin.ai.code.config.factory.service.LLMService;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryDbUtil;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.AIChatService;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.spring.boot.admin.ai.code.tools.DateTimeTool;
import org.spring.boot.admin.ai.code.tools.LostQueryTool;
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
    private final LLMFactory llmFactory;
    private final AiLowLevelChatUtil aiLowLevelChatUtil;
    private final ChatMemoryDbUtil chatMemoryDbUtil;
    private final DateTimeTool dateTimeTool;
    private final LostQueryTool lostQueryTool;

    public AIChatServiceImpl(LostRegisterService lostRegisterService, ChatSessionSerivice chatSessionSerivice,
            LLMFactory llmFactory, AiLowLevelChatUtil aiLowLevelChatUtil, ChatMemoryDbUtil chatMemoryDbUtil,
            DateTimeTool dateTimeTool, LostQueryTool lostQueryTool) {
        this.lostRegisterService = lostRegisterService;
        this.chatSessionSerivice = chatSessionSerivice;
        this.llmFactory = llmFactory;
        this.aiLowLevelChatUtil = aiLowLevelChatUtil;
        this.chatMemoryDbUtil = chatMemoryDbUtil;
        this.dateTimeTool = dateTimeTool;
        this.lostQueryTool = lostQueryTool;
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
                llmService = llmFactory.getByCode(modelCode);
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

            // 4. 工具路由决策（同步阻塞模型调用）
            ToolRouteOutput route = aiLowLevelChatUtil.callToolRoute(llmService, historyMsgList, message);
            String action = route.getAction() == null ? "chat" : route.getAction();
            log.info("工具路由决策: {}", route);
            long t4 = System.currentTimeMillis();

            Flux<String> resultFlux;
            String finalAiReply;

            switch (action) {
                case "register": {
                    // 失物登记：结构化抽取 + 入库
                    LostRegisterOutPut lostRegisterOutPut = aiLowLevelChatUtil.callLostRegister(llmService, historyMsgList, message);
                    saveLostRegister(lostRegisterOutPut);
                    finalAiReply = lostRegisterOutPut.getOutput();
                    resultFlux = Flux.just(finalAiReply);

                    saveRound(memoryid, username, String.valueOf(sessionid), message, finalAiReply);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    log.info("[耗时] 取模型={}ms, 查会话={}ms, 读历史={}ms, 路由={}ms, 登记={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3, System.currentTimeMillis() - t4);
                    break;
                }
                case "lost_query": {
                    // 工具：查询失物记录，结果回填后由模型组织语言
                    String keyword = ObjectUtils.isEmpty(route.getKeyword()) ? message : route.getKeyword();
                    String toolResult = lostQueryTool.searchLost(keyword);
                    finalAiReply = aiLowLevelChatUtil.callAnswerWithContext(llmService, historyMsgList, message, toolResult);
                    resultFlux = Flux.just(finalAiReply);

                    saveRound(memoryid, username, String.valueOf(sessionid), message, finalAiReply);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    log.info("[耗时] 取模型={}ms, 查会话={}ms, 读历史={}ms, 路由={}ms, 查询回答={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3, System.currentTimeMillis() - t4);
                    break;
                }
                case "time": {
                    // 工具：取当前时间，结果回填后由模型组织语言
                    String toolResult = dateTimeTool.currentTime();
                    finalAiReply = aiLowLevelChatUtil.callAnswerWithContext(llmService, historyMsgList, message, toolResult);
                    resultFlux = Flux.just(finalAiReply);

                    saveRound(memoryid, username, String.valueOf(sessionid), message, finalAiReply);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    log.info("[耗时] 取模型={}ms, 查会话={}ms, 读历史={}ms, 路由={}ms, 时间回答={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3, System.currentTimeMillis() - t4);
                    break;
                }
                default: {
                    // 普通闲聊流式：记忆与标题在流完成后保存
                    log.info("[耗时] 进入流式前: 取模型={}ms, 查会话={}ms, 读历史={}ms, 路由={}ms",
                            t1 - t0, t2 - t1, t3 - t2, t4 - t3);

                    StringBuilder aiFullBuffer = new StringBuilder();
                    resultFlux = aiLowLevelChatUtil.callChatStream(llmService, historyMsgList, message, aiFullBuffer)
                            .doOnComplete(() -> {
                                String aiText = aiFullBuffer.toString();
                                if (!ObjectUtils.isEmpty(aiText)) {
                                    saveRound(memoryid, username, String.valueOf(sessionid), message, aiText);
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
     * 保存一轮用户 + AI 消息到记忆库
     */
    private void saveRound(String memoryid, String username, String sessionid, String userMessage, String aiReply) {
        UserMessage userMsg = UserMessage.from(userMessage);
        AiMessage aiMsg = AiMessage.from(aiReply);
        chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, sessionid, userMsg);
        chatMemoryDbUtil.saveChatMessageToDb(memoryid, username, sessionid, aiMsg);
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
