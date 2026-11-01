package org.spring.boot.admin.ai.code.service.impl;

import java.util.List;
import java.time.LocalDateTime;
import org.spring.boot.admin.ai.code.aioutput.IntentionOutput;
import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
import org.spring.boot.admin.ai.code.config.ai.AiLowLevelChatUtil;
import org.spring.boot.admin.ai.code.config.ai.AiModelProvider;
import org.spring.boot.admin.ai.code.config.memory.ChatMemoryDbUtil;
import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.AIChatService;
import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;
import com.alibaba.fastjson2.JSONObject;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Slf4j
@Service
public class AIChatServiceImpl implements AIChatService{
    @Autowired
    private LostRegisterService lostRegisterService;
    @Autowired
    private ChatSessionSerivice chatSessionSerivice;
    @Autowired
    private AiModelProvider aiModelProvider;
    @Autowired
    private AiLowLevelChatUtil aiLowLevelChatUtil;
    @Autowired
    private ChatMemoryDbUtil chatMemoryDbUtil;


    @Override
    public Flux<String> chatStream(String data) {
        try {
            JSONObject dataObj = JSONObject.parseObject(data);
            String modelCode = dataObj.getString("model");
            String message = dataObj.getString("message");
            Integer sessionid = dataObj.getInteger("sessionid");

            ChatSessionEntity chatSessionEntity = new ChatSessionEntity();
            chatSessionEntity.setId(sessionid);
            ChatSessionEntity chatSession = chatSessionSerivice.getSessionById(chatSessionEntity);
            String memoryid = chatSession.getMemoryid();

            ChatModel chatModel = aiModelProvider.getSyncChatModel(modelCode);
            StreamingChatModel streamModel = aiModelProvider.getStreamChatModel(modelCode);

            List<ChatMessage> dbHistoryList = chatMemoryDbUtil.loadChatMessageFromDb(memoryid);
            MessageWindowChatMemory windowChatMemory = MessageWindowChatMemory.builder()
                    .maxMessages(16)
                    .build();
            dbHistoryList.forEach(windowChatMemory::add);
            List<ChatMessage> historyMsgList = windowChatMemory.messages();

            IntentionOutput intentionOutput = aiLowLevelChatUtil.callIntention(chatModel, modelCode, historyMsgList, message);
            log.info("意图为：{}", intentionOutput);

            Flux<String> resultFlux = null;
            String finalAiReply = null;

            switch (intentionOutput.getIntention()) {
                case 1:
                    LostRegisterOutPut lostRegisterOutPut = aiLowLevelChatUtil.callLostRegister(chatModel, modelCode, historyMsgList, message);
                    saveLostRegister(lostRegisterOutPut);
                    finalAiReply = lostRegisterOutPut.getOutput();
                    resultFlux = Flux.just(finalAiReply);
                    // 👉 纯新接口：分别构造 UserMessage、AiMessage，两次保存
                    UserMessage userMsg1 = UserMessage.from(message);
                    AiMessage aiMsg1 = AiMessage.from(finalAiReply);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, userMsg1);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, aiMsg1);
                    tryGenTitle(chatSession, dbHistoryList, chatModel, modelCode);
                    break;
                case 2:
                    finalAiReply = "暂未实现找到失物登记";
                    resultFlux = Flux.just(finalAiReply);
                    UserMessage userMsg2 = UserMessage.from(message);
                    AiMessage aiMsg2 = AiMessage.from(finalAiReply);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, userMsg2);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, aiMsg2);
                    tryGenTitle(chatSession, dbHistoryList, chatModel, modelCode);
                    break;
                case 3:
                    finalAiReply = "暂未实现失物查询";
                    resultFlux = Flux.just(finalAiReply);
                    UserMessage userMsg3 = UserMessage.from(message);
                    AiMessage aiMsg3 = AiMessage.from(finalAiReply);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, userMsg3);
                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, aiMsg3);
                    tryGenTitle(chatSession, dbHistoryList, chatModel, modelCode);
                    break;
                default:
                    // 闲聊流式分支，doOnComplete 里面再保存两条
                    StringBuilder aiFullBuffer = new StringBuilder();
                    resultFlux = aiLowLevelChatUtil.callChatStream(streamModel, historyMsgList, message, aiFullBuffer)
                            .doOnComplete(() -> {
                                String aiText = aiFullBuffer.toString();
                                if (!ObjectUtils.isEmpty(aiText)) {
                                    UserMessage userMsg = UserMessage.from(message);
                                    AiMessage aiMsg = AiMessage.from(aiText);
                                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, userMsg);
                                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, aiMsg);
                                }
                                tryGenTitle(chatSession, dbHistoryList, chatModel, modelCode);
                            })
                            .doOnError(e -> log.error("闲聊流式异常", e));
                    break;
            }
            return resultFlux;
        } catch (Exception e) {
            log.error("对话异常", e);
            return Flux.just("系统异常");
        }
    }

    private void tryGenTitle(ChatSessionEntity chatSession, List<ChatMessage> dbHistoryList, ChatModel chatModel, String modelCode) {
        if (!ObjectUtils.isEmpty(dbHistoryList) || !ObjectUtils.isEmpty(chatSession.getLabel())) {
            return;
        }
        try {
            TitleOutput titleOutput = aiLowLevelChatUtil.callGenTitle(chatModel, modelCode, dbHistoryList);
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
            if (lostRegisterOutPut.getCompleted()) {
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








//package org.spring.boot.admin.ai.code.service.impl;
//
//import java.time.LocalDateTime;
//import java.util.List;
//import org.spring.boot.admin.ai.code.aioutput.IntentionOutput;
//import org.spring.boot.admin.ai.code.aioutput.LostRegisterOutPut;
//import org.spring.boot.admin.ai.code.aioutput.TitleOutput;
//import org.spring.boot.admin.ai.code.config.ai.AiLowLevelChatUtil;
//import org.spring.boot.admin.ai.code.config.ai.AiModelProvider;
//import org.spring.boot.admin.ai.code.config.memory.ChatMemoryDbUtil;
//import org.spring.boot.admin.ai.code.entity.ChatSessionEntity;
//import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
//import org.spring.boot.admin.ai.code.service.AIChatService;
//import org.spring.boot.admin.ai.code.service.ChatSessionSerivice;
//import org.spring.boot.admin.ai.code.service.LostRegisterService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.util.ObjectUtils;
//import com.alibaba.fastjson2.JSONObject;
//import dev.langchain4j.data.message.ChatMessage;
//import dev.langchain4j.memory.chat.MessageWindowChatMemory;
//import dev.langchain4j.model.chat.ChatModel;
//import dev.langchain4j.model.chat.StreamingChatModel;
//import lombok.extern.slf4j.Slf4j;
//import reactor.core.publisher.Flux;
//
//@Slf4j
//@Service
//public class AIChatServiceImpl implements AIChatService{
//	@Autowired
//	private LostRegisterService lostRegisterService;
//	@Autowired
//	private ChatSessionSerivice chatSessionSerivice;
//	@Autowired
//	private AiModelProvider aiModelProvider;
//	@Autowired
//    private AiLowLevelChatUtil aiLowLevelChatUtil;
//	@Autowired
//    private ChatMemoryDbUtil chatMemoryDbUtil;
//
//
//	@Override
//    public Flux<String> chatStream(String data) {
//        try {
//            JSONObject dataObj = JSONObject.parseObject(data);
//            //1=通义千问  2=DeepSeek
//            String modelCode = dataObj.getString("model");
//            //消息
//            String message = dataObj.getString("message");
//            //会话id
//            Integer sessionid = dataObj.getInteger("sessionid");
//
//            ChatSessionEntity chatSessionEntity = new ChatSessionEntity();
//            chatSessionEntity.setId(sessionid);
//            ChatSessionEntity chatSession = chatSessionSerivice.getSessionById(chatSessionEntity);
//            String memoryid = chatSession.getMemoryid();
//
//            //获取同步模型
//            ChatModel chatModel = aiModelProvider.getSyncChatModel(modelCode);
//            //获取流式模型
//            StreamingChatModel streamModel = aiModelProvider.getStreamChatModel(modelCode);
//            
//            // 读取数据库完整历史
//            List<ChatMessage> dbHistoryList = chatMemoryDbUtil.loadChatMessageFromDb(memoryid);
//            // 滑动窗口截断，发给LLM使用；数据库保持完整记录
//            MessageWindowChatMemory windowChatMemory = MessageWindowChatMemory.builder()
//                    .maxMessages(16)
//                    .build();
//            dbHistoryList.forEach(windowChatMemory::add);
//            List<ChatMessage> historyMsgList = windowChatMemory.messages();
//
//            // ========== 底层手动调用意图识别 ==========
//            IntentionOutput intentionOutput = aiLowLevelChatUtil.callIntention(chatModel, modelCode, historyMsgList, message);
//            log.info("意图为：{}", intentionOutput);
//
//            Flux<String> resultFlux = null;
//            String finalAiReply = null;
//
//            switch (intentionOutput.getIntention()) {
//                case 1:
//                    //失物登记：同步结构化，在这里保存记忆
//                    LostRegisterOutPut lostRegisterOutPut = aiLowLevelChatUtil.callLostRegister(chatModel, modelCode, historyMsgList, message);
//                    saveLostRegister(lostRegisterOutPut);
//                    finalAiReply = lostRegisterOutPut.getOutput();
//                    resultFlux = Flux.just(finalAiReply);
//                    //结构化分支：直接保存对话入库
//                    chatMemoryDbUtil.saveChatMemoryToDb(memoryid, message, finalAiReply);
//                    //首次对话生成标题
//                    if(ObjectUtils.isEmpty(dbHistoryList) && ObjectUtils.isEmpty(chatSession.getLabel())){
//                        try {
//                            TitleOutput titleOutput = aiLowLevelChatUtil.callGenTitle(chatModel, modelCode, historyMsgList);
//                            chatSession.setLabel(titleOutput.getTitle());
//                            chatSessionSerivice.updateSessionTitle(chatSession);
//                        }catch (Exception e){
//                            log.error("生成会话标题失败",e);
//                        }
//                    }
//                    break;
//                case 2:
//                    //找到失物登记
//                    finalAiReply = "暂未实现找到失物登记";
//                    resultFlux = Flux.just(finalAiReply);
//                    chatMemoryDbUtil.saveChatMemoryToDb(memoryid, message, finalAiReply);
//                    if(ObjectUtils.isEmpty(dbHistoryList) && ObjectUtils.isEmpty(chatSession.getLabel())){
//                        try {
//                            TitleOutput titleOutput = aiLowLevelChatUtil.callGenTitle(chatModel, modelCode, historyMsgList);
//                            chatSession.setLabel(titleOutput.getTitle());
//                            chatSessionSerivice.updateSessionTitle(chatSession);
//                        }catch (Exception e){
//                            log.error("生成会话标题失败",e);
//                        }
//                    }
//                    break;
//                case 3:
//                    //失物查询
//                    finalAiReply = "暂未实现失物查询";
//                    resultFlux = Flux.just(finalAiReply);
//                    chatMemoryDbUtil.saveChatMessageToDb(memoryid, message, finalAiReply);
//                    if(ObjectUtils.isEmpty(dbHistoryList) && ObjectUtils.isEmpty(chatSession.getLabel())){
//                        try {
//                            TitleOutput titleOutput = aiLowLevelChatUtil.callGenTitle(chatModel, modelCode, historyMsgList);
//                            chatSession.setLabel(titleOutput.getTitle());
//                            chatSessionSerivice.updateSessionTitle(chatSession);
//                        }catch (Exception e){
//                            log.error("生成会话标题失败",e);
//                        }
//                    }
//                    break;
//                default:
//                    //闲聊：底层流式ChatRequest；记忆、标题全部放到 doOnComplete，主线程不做保存
//                    StringBuilder aiFullBuffer = new StringBuilder();
//                    resultFlux = aiLowLevelChatUtil.callChatStream(streamModel, historyMsgList, message, aiFullBuffer)
//                    		.doOnComplete(() -> {
//                                String aiText = aiFullBuffer.toString();
//                                if (!ObjectUtils.isEmpty(aiText)) {
//                                    chatMemoryDbUtil.saveChatMemoryToDb(memoryid, message, aiText);
//                                }
//                                //只有第一次对话（历史为空）生成会话标题
//                                if(ObjectUtils.isEmpty(dbHistoryList) && ObjectUtils.isEmpty(chatSession.getLabel())){
//                                    try {
//                                        TitleOutput titleOutput = aiLowLevelChatUtil.callGenTitle(chatModel, modelCode, historyMsgList);
//                                        chatSession.setLabel(titleOutput.getTitle());
//                                        chatSessionSerivice.updateSessionTitle(chatSession);
//                                    }catch (Exception e){
//                                        log.error("生成会话标题失败",e);
//                                    }
//                                }
//                            })
//                    		.doOnError(e -> log.error("闲聊流式异常", e));
//                    break;
//            }
//
//            // ===================== 删除下面2块！！ =====================
//            // chatMemoryDbUtil.saveChatMemoryToDb(memoryid, message, finalAiReply);
//            // if (ObjectUtils.isEmpty(chatSession.getLabel())) { ... }
//
//            return resultFlux;
//        } catch (Exception e) {
//            log.error("对话异常", e);
//            return Flux.just("系统异常");
//        }
//    }
//
//
//    private void saveLostRegister(LostRegisterOutPut lostRegisterOutPut) {
//        if (lostRegisterOutPut == null) {
//            return;
//        }
//        log.info("失物登记解析结果:{}", lostRegisterOutPut);
//        try {
//            if (lostRegisterOutPut.getCompleted()) {
//                LostRegisterEntity lostRegisterEntity = new LostRegisterEntity();
//                lostRegisterEntity.setUsername(lostRegisterOutPut.getUsername());
//                lostRegisterEntity.setPhone(lostRegisterOutPut.getPhone());
//                lostRegisterEntity.setLostname(lostRegisterOutPut.getLostname());
//                lostRegisterEntity.setLosttype(lostRegisterOutPut.getLosttype());
//                lostRegisterEntity.setTime(LocalDateTime.now());
//                lostRegisterService.add(lostRegisterEntity);
//                log.info("失物登记信息入库成功");
//            }
//        } catch (Exception e) {
//            log.error("失物登记数据库入库失败", e);
//        }
//    }
//}
