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

/**
 * AI 对话编排服务。
 *
 * <p>负责解析前端请求、选择模型、读取最近对话、执行意图路由，
 * 并根据路由结果完成失物登记、失物检索、时间查询或流式闲聊。</p>
 *
 * <p>数据库保存完整聊天记录；每次模型调用只把最近 16 条消息放入
 * {@link MessageWindowChatMemory}。</p>
 *
 * <p>当前路由结果中的 {@code keyword} 字段会由模型生成，
 * 但检索分支实际使用的是用户原始输入 {@code message}，
 * 尚未使用 keyword 作为独立检索词。</p>
 *
 * 作者：贾二凯
 */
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

    public AIChatServiceImpl(
            LostRegisterService lostRegisterService,
            ChatSessionService chatSessionService,
            LlmFactory llmFactory,
            AiLowLevelChatUtil aiLowLevelChatUtil,
            ChatMemoryManager chatMemoryManager,
            DateTimeTool dateTimeTool,
            VectorRetriever vectorRetriever,
            VectorIngestService vectorIngestService) {
        this.lostRegisterService = lostRegisterService;
        this.chatSessionService = chatSessionService;
        this.llmFactory = llmFactory;
        this.aiLowLevelChatUtil = aiLowLevelChatUtil;
        this.chatMemoryManager = chatMemoryManager;
        this.dateTimeTool = dateTimeTool;
        this.vectorRetriever = vectorRetriever;
        this.vectorIngestService = vectorIngestService;
    }

    /**
     * 处理一次流式对话请求。
     *
     * <p>同步预处理阶段的异常会被捕获并转换为单条错误文本；
     * 流式模型开始输出后的异常由 Reactor 错误信号传播，
     * 当前 {@code doOnError} 只记录日志，没有转换为友好的 Flux 错误消息。</p>
     *
     * @param data 前端提交的 JSON 字符串
     * @return AI 回复文本流
     */
    @Override
    public Flux<String> chatStream(String data) {
        try {
            JSONObject dataObj = JSONObject.parseObject(data);

            String modelCode = dataObj.getString("model");
            String message = dataObj.getString("message");
            String username = dataObj.getString("username");
            Integer sessionid = dataObj.getInteger("sessionid");

            // 1. 根据模型编码获取策略；非法编码返回友好提示
            LlmService llmService;
            try {
                llmService = llmFactory.getByCode(modelCode);
            } catch (IllegalArgumentException ex) {
                log.warn("非法模型编码: {}", modelCode);
                return Flux.just("所选模型不可用，请重新选择");
            }

            // 2. 查询当前会话，获取记忆标识 memoryid
            ChatSessionEntity chatSessionEntity = new ChatSessionEntity();
            chatSessionEntity.setId(sessionid);

            ChatSessionEntity chatSession =
                    chatSessionService.getSessionById(chatSessionEntity);

            String memoryid = chatSession.getMemoryid();

            // 3. 读取数据库中的完整历史，并截取最近 16 条作为模型上下文
            List<ChatMessage> dbHistoryList =
                    chatMemoryManager.loadChatMessageFromDb(
                            memoryid,
                            username
                    );

            MessageWindowChatMemory windowChatMemory =
                    MessageWindowChatMemory.builder()
                            .maxMessages(16)
                            .build();

            dbHistoryList.forEach(windowChatMemory::add);

            List<ChatMessage> historyMsgList =
                    windowChatMemory.messages();

            // 4. 调用模型进行意图路由
            ToolRouteOutput route = aiLowLevelChatUtil.callToolRoute(
                    llmService,
                    historyMsgList,
                    message
            );

            // 模型未返回 action 时默认按普通闲聊处理
            String action = route.getAction() == null
                    ? "chat"
                    : route.getAction();

            log.info("工具路由决策: {}", route);

            Flux<String> resultFlux;
            String finalAiReply;

            switch (action) {
                case "register": {
                    // 多轮对话中抽取登记字段；信息完整时入库并写向量
                    LostRegisterOutput lostRegisterOutput =
                            aiLowLevelChatUtil.callLostRegister(
                                    llmService,
                                    historyMsgList,
                                    message
                            );

                    LostRegisterEntity entity =
                            saveLostRegister(lostRegisterOutput);

                    if (entity != null) {
                        vectorIngestService.ingestLost(entity);
                    }

                    // 即使字段不完整或入库失败，也使用模型生成的追问/提示文案
                    finalAiReply = lostRegisterOutput.getOutput();
                    resultFlux = Flux.just(finalAiReply);

                    saveRound(
                            memoryid,
                            username,
                            String.valueOf(sessionid),
                            message,
                            finalAiReply
                    );

                    // 标题生成使用本轮入库前查询到的历史列表
                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    break;
                }

                case "lost_query": {
                    // 向量语义召回与关键词兜底合并后，将资料交给模型组织回答
                    List<RetrievedItem> lostHits =
                            vectorRetriever.search("lost", message);

                    String context =
                            vectorRetriever.buildContext(lostHits);

                    String toolResult = ObjectUtils.isEmpty(context)
                            ? "未查询到相关失物记录。"
                            : context;

                    finalAiReply =
                            aiLowLevelChatUtil.callAnswerWithContext(
                                    llmService,
                                    historyMsgList,
                                    message,
                                    toolResult
                            );

                    resultFlux = Flux.just(finalAiReply);

                    saveRound(
                            memoryid,
                            username,
                            String.valueOf(sessionid),
                            message,
                            finalAiReply
                    );

                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    break;
                }

                case "time": {
                    // 调用本地时间工具，再把结果作为上下文交给模型润色
                    String toolResult = dateTimeTool.currentTime();

                    finalAiReply =
                            aiLowLevelChatUtil.callAnswerWithContext(
                                    llmService,
                                    historyMsgList,
                                    message,
                                    toolResult
                            );

                    resultFlux = Flux.just(finalAiReply);

                    saveRound(
                            memoryid,
                            username,
                            String.valueOf(sessionid),
                            message,
                            finalAiReply
                    );

                    tryGenTitle(chatSession, dbHistoryList, llmService);
                    break;
                }

                default: {
                    // 普通闲聊使用流式输出；完整回答在流完成后保存
                    StringBuilder aiFullBuffer = new StringBuilder();

                    resultFlux = aiLowLevelChatUtil.callChatStream(
                                    llmService,
                                    historyMsgList,
                                    message,
                                    aiFullBuffer
                            )
                            .doOnComplete(() -> {
                                String aiText = aiFullBuffer.toString();

                                if (!ObjectUtils.isEmpty(aiText)) {
                                    saveRound(
                                            memoryid,
                                            username,
                                            String.valueOf(sessionid),
                                            message,
                                            aiText
                                    );
                                }

                                tryGenTitle(
                                        chatSession,
                                        dbHistoryList,
                                        llmService
                                );
                            })
                            .doOnError(e ->
                                    log.error("闲聊流式异常", e));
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
     * 保存一轮用户消息和 AI 回复。
     *
     * @param memoryid  会话记忆标识
     * @param username  用户名
     * @param sessionid 前端会话 ID
     * @param userMessage 用户原始输入
     * @param aiReply   AI 最终回复
     */
    private void saveRound(
            String memoryid,
            String username,
            String sessionid,
            String userMessage,
            String aiReply) {

        UserMessage userMsg = UserMessage.from(userMessage);
        AiMessage aiMsg = AiMessage.from(aiReply);

        chatMemoryManager.saveChatMessageToDb(
                memoryid,
                username,
                sessionid,
                userMsg
        );

        chatMemoryManager.saveChatMessageToDb(
                memoryid,
                username,
                sessionid,
                aiMsg
        );
    }

    /**
     * 仅在首次对话且会话标题为空时生成标题。
     *
     * <p>当前判断使用的是本轮消息保存前查询出的 {@code dbHistoryList}，
     * 因此首轮对话时历史为空、标题为空，会触发标题生成。</p>
     *
     * <p>标题生成失败只记录日志，不影响对话主流程。</p>
     *
     * @param chatSession    当前会话实体
     * @param dbHistoryList 本轮请求开始时查询到的历史消息
     * @param llmService     当前模型策略
     */
    private void tryGenTitle(
            ChatSessionEntity chatSession,
            List<ChatMessage> dbHistoryList,
            LlmService llmService) {

        // 已有历史消息或已有标题时不再生成
        if (!ObjectUtils.isEmpty(dbHistoryList)
                || !ObjectUtils.isEmpty(chatSession.getLabel())) {
            return;
        }

        try {
            TitleOutput titleOutput =
                    aiLowLevelChatUtil.callGenTitle(
                            llmService,
                            dbHistoryList
                    );

            chatSession.setLabel(titleOutput.getTitle());
            chatSessionService.updateSessionTitle(chatSession);
        } catch (Exception e) {
            log.error("生成会话标题失败", e);
        }
    }

    /**
     * 将已确认完整的失物登记信息保存到 MySQL。
     *
     * <p>只有模型返回 {@code completed=true} 时才执行入库。
     * 入库成功后返回带自增主键的实体，用于后续向量写入；
     * 字段不完整、入参为空或数据库异常时返回 null。</p>
     *
     * <p>数据库异常当前会被捕获并记录，不会继续向上抛出；
     * 对话回复仍使用模型生成的 output。</p>
     *
     * @param lostRegisterOutput 模型抽取的登记结果
     * @return 入库成功后的失物实体；未入库时返回 null
     */
    private LostRegisterEntity saveLostRegister(
            LostRegisterOutput lostRegisterOutput) {

        if (lostRegisterOutput == null) {
            return null;
        }

        log.info("失物登记解析结果:{}", lostRegisterOutput);

        try {
            if (Boolean.TRUE.equals(lostRegisterOutput.getCompleted())) {
                LostRegisterEntity lostRegisterEntity =
                        new LostRegisterEntity();

                lostRegisterEntity.setUsername(
                        lostRegisterOutput.getUsername()
                );
                lostRegisterEntity.setPhone(
                        lostRegisterOutput.getPhone()
                );
                lostRegisterEntity.setLostname(
                        lostRegisterOutput.getLostname()
                );
                lostRegisterEntity.setLosttype(
                        lostRegisterOutput.getLosttype()
                );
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
