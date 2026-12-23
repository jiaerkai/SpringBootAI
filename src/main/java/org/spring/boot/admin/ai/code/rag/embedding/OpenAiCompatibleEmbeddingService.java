package org.spring.boot.admin.ai.code.rag.embedding;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.spring.boot.admin.ai.code.rag.config.Embedding;
import org.spring.boot.admin.ai.code.rag.config.RagProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import lombok.extern.slf4j.Slf4j;

/**
 * 基于 OpenAI 兼容协议的 Embedding 实现。
 *
 * <p>通过 JDK 自带的 HttpClient 调用 {@code /embeddings} 接口，
 * 解析响应中的 {@code data[0].embedding} 数组。</p>
 *
 * <p>当前实现按单条文本调用；{@link #embedAll(List)} 是顺序调用的预留方法，
 * 并没有使用批量请求或并发请求。</p>
 *
 * 作者：贾二凯
 */
@Slf4j
@Service
public class OpenAiCompatibleEmbeddingService implements EmbeddingService {

    private final RagProperties ragProperties;

    /**
     * HTTP 客户端在构造当前服务时创建，连接超时固定为 5 秒。
     */
    private final HttpClient httpClient;

    public OpenAiCompatibleEmbeddingService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /**
     * 调用 Embedding 接口生成单条文本向量。
     *
     * @param text 待向量化文本
     * @return 向量数组
     * @throws IllegalStateException 文本为空、HTTP 状态异常、响应结构错误或网络调用失败时抛出
     */
    @Override
    public float[] embed(String text) {
        if (ObjectUtils.isEmpty(text)) {
            return new float[0];
        }

        Embedding config = ragProperties.getEmbedding();

        // 组装 OpenAI 兼容的 embeddings 请求体
        JSONObject body = new JSONObject();
        body.put("model", config.getModel());
        body.put("input", text);
        body.put("dimensions", config.getDimensions());

        // 构造请求：POST {baseUrl}/embeddings，并携带 Bearer Token
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getBaseUrl() + "/embeddings"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString()))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            // 非 200 状态码视为调用失败，记录响应体后抛出统一异常
            if (response.statusCode() != 200) {
                log.error("embedding 接口返回异常 status={}, body={}",
                        response.statusCode(), response.body());
                throw new IllegalStateException(
                        "向量化服务异常: " + response.statusCode()
                );
            }

            JSONObject result = JSON.parseObject(response.body());
            JSONArray data = result.getJSONArray("data");

            if (data == null || data.isEmpty()) {
                throw new IllegalStateException("embedding 返回为空");
            }

            // 当前只取第一条输入对应的向量；本方法一次只发送一条 input
            JSONArray embedding = data.getJSONObject(0)
                    .getJSONArray("embedding");

            float[] vector = new float[embedding.size()];
            for (int i = 0; i < embedding.size(); i++) {
                vector[i] = embedding.getFloatValue(i);
            }
            return vector;
        } catch (Exception e) {
            log.error("文本向量化失败: {}", text, e);
            throw new IllegalStateException("向量化失败", e);
        }
    }

    /**
     * 顺序生成多条文本的向量。
     *
     * <p>该方法当前没有批量调用接口，也没有并发处理；
     * 数据量较大时可能产生较多网络请求。</p>
     *
     * @param texts 文本列表
     * @return 与入参顺序一致的向量列表
     */
    public List<float[]> embedAll(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }
}
