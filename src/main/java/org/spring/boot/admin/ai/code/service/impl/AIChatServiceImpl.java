package org.spring.boot.admin.ai.code.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.spring.boot.admin.ai.code.dto.ai.LostRegisterOutput;
import org.spring.boot.admin.ai.code.dto.ai.TitleOutput;
import org.spring.boot.admin.ai.code.dto.ai.ToolRouteOutput;
import org.spring.boot.admin.ai.code.config.llm.AiLowLevelChatUtil;
import org.spring.boot.admin.ai.code.config.llm.LlmFactory;
import org.spring.boot.admin.ai.code.config.llm.LlmService;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryManager;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.rag.ingest.VectorIngestService;
import org.spring.boot.admin.ai.code.rag.retrieval.RetrievedItem;
import org.spring.boot.admin.ai.code.rag.retrieval.VectorRetriever;
import org.spring.boot.admin.ai.code.service.AIChatService;
import org.spring.boot.admin.ai.code.service.ChatSessionService;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.spring.boot.admin.ai.code.tools.DateTimeTool;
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
    private final ChatSessionService chatSessionService;
    private final LlmFactory llmFactory;
    private final AiLowLevelChatUtil aiLowLevelChatUtil;
    private final ChatMemoryManager chatMemoryManager;
    private final DateTimeTool dateTimeTool;
    private final VectorRetriever vectorRetriever;
    private final VectorIngestService vectorIngestService;

    public AIChatServiceImpl(LostRegisterService lostRegisterService, ChatSessionService chatSessionService,
            LlmFactory llmFactory, AiLowLevelChatUtil aiLowLevelChatUtil, ChatMemoryManager chatMemoryManager,
            DateTimeTool dateTimeTool, VectorRetriever vectorRetriever, VectorIngestService vectorIngestService) {
        this.lostRegisterService = lostRegisterService;
        this.chatSessionService = chatSessionService;
        this.llmFactory = llmFactory;
        this.aiLowLevelChatUtil = aiLowLevelChatUtil;
        this.chatMemoryManager = chatMemoryManager;
        this.dateTimeTool = dateTimeTool;
        this.vectorRetriever = vectorRetriever;
        this.vectorIngestService = vectorIngestService;
    }

    @Override
    public Flux<String> chatStream(String data) {
        try {
            JSONObject dataObj = JSONObject.parseObject(data);
            String modelCode = dataObj.getString("model");
            String message = dataObj.getString("message");
            String username = dataObj.getString("username");
            Integer sessionid = dataObj.getInteger("sessionid");

            // 1. 工厂按 code 取模型策略；非法模型直接返回友好提示，不静默回退
            LlmService llmService;
            try {
                llmService = llmFactory.getByCode(modelCode);
            } catch (IllegalArgumentException ex) {
                log.warn("非法模型编码: {}", modelCode);
                return Flux.just("所选模型不可用，请重新选择");
            }

            // 2. 查会话，取 memoryid
            ChatSessionEntity chatSessionEntity = new ChatSessionEntity();
            chatSessionEntity.setId(sessionid);
            ChatSessionEntity chatSession = chatSessionService.getSessionById(chatSessionEntity);
            String memoryid = chatSession.getMemoryid();

            // 3. 读取历史并截 16 条窗口
            List<ChatMessage> dbHistoryList = chatMemoryManager.loadChatMessageFromDb(memoryid, username);
            MessageWindowChatMemory windowChatMemory = MessageWindowChatMemory.builder()
                    .maxMessages(16)
                    .build();
            dbHistoryList.forEach(windowChatMemory::add);
            List<ChatMessage> historyMsgList = windowChatMemory.messages();

            // 4. 工具路由决策（同步阻塞模型调用）
            ToolRouteOutput route = aiLowLevelChatUtil.callToolRoute(llmService, historyMsgList, message);
            String action = route.getAction() == null ? "chat" : route.getAction();
            log.info("工具路由决策: {}", route);

            Flux<String> resultFlux;
            String finalAiReply;

            switch (action) {
                case "register": {
                    // 失物登记：结构化抽取 + 入库，成功后写入向量库
                    LostRegisterOutput lostRegisterOutput = aiLowLevelChatUtil.callLostRegister(llmService, historyMsgList, message);
                    LostRegisterEntity entity = saveLostRegister(lostRegisterOutput);
                    if (entity != null) {
                        vectorIngestService.ingestLost(entity);
                    }
                    finalAiReply = lostRegisterOutput.getOutput();
                    resultFlux = Flux.just(finalAiReply);

                    saveRound(memoryid, username, String.valueOf(sessionid), message, finalAiReply);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    break;
                }
                case "lost_query": {
                    // 向量语义召回 + 关键词兜底，命中片段回填后由模型组织语言
                    List<RetrievedItem> lostHits = vectorRetriever.search("lost", message);
                    String context = vectorRetriever.buildContext(lostHits);
                    String toolResult = ObjectUtils.isEmpty(context) ? "未查询到相关失物记录。" : context;
                    finalAiReply = aiLowLevelChatUtil.callAnswerWithContext(llmService, historyMsgList, message, toolResult);
                    resultFlux = Flux.just(finalAiReply);

                    saveRound(memoryid, username, String.valueOf(sessionid), message, finalAiReply);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    break;
                }
                case "time": {
                    // 工具：取当前时间，结果回填后由模型组织语言
                    String toolResult = dateTimeTool.currentTime();
                    finalAiReply = aiLowLevelChatUtil.callAnswerWithContext(llmService, historyMsgList, message, toolResult);
                    resultFlux = Flux.just(finalAiReply);

                    saveRound(memoryid, username, String.valueOf(sessionid), message, finalAiReply);
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    break;
                }
                default: {
                    // 普通闲聊流式：记忆与标题在流完成后保存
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
        chatMemoryManager.saveChatMessageToDb(memoryid, username, sessionid, userMsg);
        chatMemoryManager.saveChatMessageToDb(memoryid, username, sessionid, aiMsg);
    }

    /**
     * 仅首次对话生成标题
     */
    private void tryGenTitle(ChatSessionEntity chatSession, List<ChatMessage> dbHistoryList, LlmService llmService) {
        if (!ObjectUtils.isEmpty(dbHistoryList) || !ObjectUtils.isEmpty(chatSession.getLabel())) {
            return;
        }
        try {
            TitleOutput titleOutput = aiLowLevelChatUtil.callGenTitle(llmService, dbHistoryList);
            chatSession.setLabel(titleOutput.getTitle());
            chatSessionService.updateSessionTitle(chatSession);
        } catch (Exception e) {
            log.error("生成会话标题失败", e);
        }
    }

    /**
     * 失物登记入库；返回入库实体（含回填主键），信息不全返回 null
     */
    private LostRegisterEntity saveLostRegister(LostRegisterOutput lostRegisterOutput) {
        if (lostRegisterOutput == null) {
            return null;
        }
        log.info("失物登记解析结果:{}", lostRegisterOutput);
        try {
            if (Boolean.TRUE.equals(lostRegisterOutput.getCompleted())) {
                LostRegisterEntity lostRegisterEntity = new LostRegisterEntity();
                lostRegisterEntity.setUsername(lostRegisterOutput.getUsername());
                lostRegisterEntity.setPhone(lostRegisterOutput.getPhone());
                lostRegisterEntity.setLostname(lostRegisterOutput.getLostname());
                lostRegisterEntity.setLosttype(lostRegisterOutput.getLosttype());
                lostRegisterEntity.setTime(LocalDateTime.now());
                lostRegisterService.add(lostRegisterEntity);
                log.info("失物登记信息入库成功");
                return lostRegisterEntity;
            }
        } catch (Exception e) {
            log.error("失物登记数据库入库失败", e);
        }
        return null;
    }
}
