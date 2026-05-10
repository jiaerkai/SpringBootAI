package org.spring.boot.admin.ai.code.config.websocket;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONArray;
import org.json.JSONObject;
import org.spring.boot.admin.ai.code.config.xfyun.XfyunConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;

/**
 * 语音转写WebSocket端点
 * 前端 → 后端 → 讯飞
 */
@Slf4j
@ServerEndpoint("/api/voice/stream")
@Component
public class VoiceStreamEndpoint {

    private static XfyunConfig xfyunConfig;
    
    @Autowired
    public void setXfyunConfig(XfyunConfig config) {
        VoiceStreamEndpoint.xfyunConfig = config;
    }
    
    // 前端连接
    private Session clientSession;
    
    // 讯飞WebSocket客户端
    private WebSocketClient xunfeiWebSocket;
    
    // 结束标识
    private volatile boolean isEnd = false;

    /**
     * 前端连接建立
     */
    @OnOpen
    public void onOpen(Session session) {
        this.clientSession = session;
        log.info("前端WebSocket连接建立: {}", session.getId());
        
        try {
            connectToXunfei();
        } catch (Exception e) {
            log.error("连接讯飞失败", e);
            sendErrorToClient("连接讯飞服务失败: " + e.getMessage());
        }
    }

    /**
     * 接收前端音频数据（二进制）
     */
    @OnMessage
    public void onBinaryMessage(byte[] audioData) {
        if (xunfeiWebSocket != null && xunfeiWebSocket.isOpen() && !isEnd) {
            try {
                // 转发音频数据给讯飞
                xunfeiWebSocket.send(audioData);
            } catch (Exception e) {
                log.error("转发音频数据失败", e);
            }
        }
    }

    /**
     * 接收前端文本消息（如结束标识）
     */
    @OnMessage
    public void onTextMessage(String message) {
        log.info("收到前端文本消息: {}", message);
        try {
            JSONObject json = new JSONObject(message);
            if (json.has("end") && json.getBoolean("end")) {
                sendEndToXunfei();
            }
        } catch (Exception e) {
            log.error("处理文本消息失败", e);
        }
    }

    /**
     * 前端连接关闭
     */
    @OnClose
    public void onClose(Session session) {
        log.info("前端WebSocket连接关闭: {}", session.getId());
        closeAll();
    }

    /**
     * WebSocket错误
     */
    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket错误", error);
        closeAll();
    }

    /**
     * 连接讯飞WebSocket（使用官方方式）
     */
    private void connectToXunfei() throws Exception {
        String wsUrl = buildXunfeiUrl();
        log.info("连接讯飞WebSocket: {}", wsUrl);
        
        xunfeiWebSocket = new WebSocketClient(new URI(wsUrl)) {
            @Override
            public void onOpen(ServerHandshake handshakedata) {
                log.info("讯飞WebSocket连接成功");
            }
            
            @Override
            public void onMessage(String message) {
                handleXunfeiMessage(message);
            }
            
            @Override
            public void onClose(int code, String reason, boolean remote) {
                log.info("讯飞WebSocket关闭: {} - {}", code, reason);
                xunfeiWebSocket = null;
            }
            
            @Override
            public void onError(Exception ex) {
                log.error("讯飞WebSocket错误", ex);
                xunfeiWebSocket = null;
            }
        };
        
        // 阻塞连接，等待15秒
        xunfeiWebSocket.connectBlocking(15, TimeUnit.SECONDS);
    }

    /**
     * 构建讯飞WebSocket URL
     */
    private String buildXunfeiUrl() throws Exception {
        String baseUrl = "wss://office-api-ast-dx.iflyaisol.com/ast/communicate/v1";
        
        // 时间戳
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ");
        String utc = sdf.format(new Date());
        
        // UUID
        String uuid = UUID.randomUUID().toString().replaceAll("-", "");
        
        // 构建参数（TreeMap自动排序）
        Map<String, String> params = new TreeMap<>();
        params.put("appId", xfyunConfig.getAppId());
        params.put("accessKeyId", xfyunConfig.getApiKey());
        params.put("uuid", uuid);
        params.put("utc", utc);
        params.put("audio_encode", "pcm_s16le");
        params.put("lang", "autodialect");
        params.put("samplerate", "16000");
        
        // 生成签名
        String signature = generateSignature(params);
        params.put("signature", signature);
        
        // 拼接URL
        StringBuilder url = new StringBuilder(baseUrl).append("?");
        boolean first = true;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (!first) {
                url.append("&");
            }
            url.append(URLEncoder.encode(entry.getKey(), "UTF-8"))
               .append("=")
               .append(URLEncoder.encode(entry.getValue(), "UTF-8"));
            first = false;
        }
        
        return url.toString();
    }

    /**
     * 生成HMAC-SHA1签名
     */
    private String generateSignature(Map<String, String> params) throws Exception {
        // 构建baseString
        StringBuilder baseString = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            
            // 跳过signature
            if ("signature".equals(key)) continue;
            if (value == null || value.trim().isEmpty()) continue;
            
            if (!first) {
                baseString.append("&");
            }
            baseString.append(URLEncoder.encode(key, "UTF-8"))
                     .append("=")
                     .append(URLEncoder.encode(value, "UTF-8"));
            first = false;
        }
        
        // HMAC-SHA1加密
        Mac mac = Mac.getInstance("HmacSHA1");
        SecretKeySpec spec = new SecretKeySpec(
            xfyunConfig.getApiSecret().getBytes(StandardCharsets.UTF_8), 
            "HmacSHA1"
        );
        mac.init(spec);
        byte[] hash = mac.doFinal(baseString.toString().getBytes(StandardCharsets.UTF_8));
        
        // Base64编码
        return Base64.getEncoder().encodeToString(hash);
    }

    /**
     * 处理讯飞返回消息
     */
    private void handleXunfeiMessage(String message) {
        try {
            JSONObject json = new JSONObject(message);
            String msgType = json.optString("msg_type");
            
            if ("result".equals(msgType)) {
                // 解析结果（返回Map）
                Map<String, Object> parseResult = parseXunfeiResult(json);
                if (parseResult != null) {
                    String text = (String) parseResult.get("text");
                    int type = (Integer) parseResult.get("type");
                    
                    if (text != null && !text.isEmpty()) {
                        JSONObject result = new JSONObject();
                        result.put("text", text);
                        // type=0 表示确定性结果（一句话说完）
                        // type=1 表示中间结果（正在说）
                        result.put("isFinal", type == 0);
                        
                        log.info("识别结果: {}, type={}, isFinal={}", text, type, type == 0);
                        sendToClient(result.toString());
                    }
                }
            } else if ("error".equals(msgType)) {
                String desc = json.optString("desc");
                log.error("讯飞返回错误: {}", desc);
                sendErrorToClient(desc);
            } else if ("action".equals(msgType)) {
                log.info("讯飞握手成功: {}", json.toString());
            }
        } catch (Exception e) {
            log.error("处理讯飞消息失败: {}", message, e);
        }
    }

    /**
     * 解析讯飞识别结果（返回text和type）
     */
    private Map<String, Object> parseXunfeiResult(JSONObject json) {
        Map<String, Object> result = new HashMap<>();
        StringBuilder text = new StringBuilder();
        int type = 1; // 默认中间结果
        
        try {
            JSONObject data = json.optJSONObject("data");
            if (data == null) return null;
            
            JSONObject cn = data.optJSONObject("cn");
            if (cn == null) return null;
            
            JSONObject st = cn.optJSONObject("st");
            if (st == null) return null;
            
            // 获取type：0=确定性结果，1=中间结果
            type = st.optInt("type", 1);
            
            JSONArray rt = st.optJSONArray("rt");
            if (rt == null) {
                result.put("text", "");
                result.put("type", type);
                return result;
            }
            
            for (int i = 0; i < rt.length(); i++) {
                JSONObject rtItem = rt.getJSONObject(i);
                JSONArray ws = rtItem.optJSONArray("ws");
                if (ws == null) continue;
                
                for (int j = 0; j < ws.length(); j++) {
                    JSONObject wsItem = ws.getJSONObject(j);
                    JSONArray cw = wsItem.optJSONArray("cw");
                    if (cw == null) continue;
                    
                    for (int k = 0; k < cw.length(); k++) {
                        JSONObject cwItem = cw.getJSONObject(k);
                        String w = cwItem.optString("w");
                        if (w != null && !w.isEmpty()) {
                            text.append(w);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("解析讯飞结果失败", e);
        }
        
        result.put("text", text.toString());
        result.put("type", type);
        return result;
    }

    /**
     * 发送结束标识给讯飞
     */
    private void sendEndToXunfei() {
        if (xunfeiWebSocket != null && xunfeiWebSocket.isOpen()) {
            try {
                isEnd = true;
                JSONObject endMsg = new JSONObject();
                endMsg.put("end", true);
                endMsg.put("sessionId", UUID.randomUUID().toString());
                xunfeiWebSocket.send(endMsg.toString());
                log.info("发送结束标识给讯飞");
            } catch (Exception e) {
                log.error("发送结束标识失败", e);
            }
        }
    }

    /**
     * 发送消息给前端
     */
    private void sendToClient(String message) {
        if (clientSession != null && clientSession.isOpen()) {
            try {
                clientSession.getAsyncRemote().sendText(message);
            } catch (Exception e) {
                log.error("发送消息给前端失败", e);
            }
        }
    }

    /**
     * 发送错误给前端
     */
    private void sendErrorToClient(String error) {
        JSONObject result = new JSONObject();
        result.put("error", error);
        sendToClient(result.toString());
    }

    /**
     * 关闭所有连接
     */
    private void closeAll() {
        // 关闭讯飞连接
        try {
            if (xunfeiWebSocket != null && xunfeiWebSocket.isOpen()) {
                xunfeiWebSocket.close();
            }
        } catch (Exception e) {
            log.error("关闭讯飞连接失败", e);
        }
        
        // 关闭前端连接
        try {
            if (clientSession != null && clientSession.isOpen()) {
                clientSession.close();
            }
        } catch (Exception e) {
            log.error("关闭前端连接失败", e);
        }
        
        xunfeiWebSocket = null;
        clientSession = null;
    }
}
