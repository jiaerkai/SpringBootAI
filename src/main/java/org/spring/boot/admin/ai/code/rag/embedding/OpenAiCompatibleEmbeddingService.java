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
 * OpenAI 兼容协议的 embedding 实现
 * 对接百炼 / 其他兼容 /embeddings 接口的向量模型
 *
 * 作者：贾二凯
 */
@Slf4j
@Service
public class OpenAiCompatibleEmbeddingService implements EmbeddingService {

    private final RagProperties ragProperties;
    private final HttpClient httpClient;

    public OpenAiCompatibleEmbeddingService(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public float[] embed(String text) {
        if (ObjectUtils.isEmpty(text)) {
            return new float[0];
        }

        Embedding config = ragProperties.getEmbedding();

        JSONObject body = new JSONObject();
        body.put("model", config.getModel());
        body.put("input", text);
        body.put("dimensions", config.getDimensions());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getBaseUrl() + "/embeddings"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString()))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("embedding 接口返回异常 status={}, body={}", response.statusCode(), response.body());
                throw new IllegalStateException("向量化服务异常: " + response.statusCode());
            }

            JSONObject result = JSON.parseObject(response.body());
            JSONArray data = result.getJSONArray("data");
            if (data == null || data.isEmpty()) {
                throw new IllegalStateException("embedding 返回为空");
            }
            JSONArray embedding = data.getJSONObject(0).getJSONArray("embedding");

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
     * 批量向量化（预留，FAQ 切片时用）
     */
    public List<float[]> embedAll(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }
}
