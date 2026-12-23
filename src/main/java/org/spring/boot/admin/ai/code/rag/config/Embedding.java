package org.spring.boot.admin.ai.code.rag.config;

import lombok.Data;

/**
 * Embedding 向量化模型配置。
 *
 * <p>对应 application.properties 中的 {@code rag.embedding.*}。</p>
 *
 * 作者：贾二凯
 * 2026年12月22日
 */
@Data
public class Embedding {

    /**
     * Embedding 服务地址，当前使用 OpenAI 兼容的 /embeddings 接口。
     */
    private String baseUrl;

    /**
     * 调用 Embedding 接口所需的 API Key。
     */
    private String apiKey;

    /**
     * 向量模型名称，例如 text-embedding-v4。
     */
    private String model;

    /**
     * 向量维度；不同模型支持的维度可能不同，需与实际模型保持一致。
     */
    private Integer dimensions = 1024;
}
