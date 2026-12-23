package org.spring.boot.admin.ai.code.rag.config;

import lombok.Data;

/**
 * 向量化配置
 * 
 * 作者：贾二凯
 * 2026年12月22日
 */
@Data
public class Embedding {

    /**
     * embedding 服务地址（OpenAI 兼容）
     */
    private String baseUrl;

    /**
     * 接口密钥
     */
    private String apiKey;

    /**
     * 向量模型名
     */
    private String model;

    /**
     * 向量维度
     */
    private Integer dimensions = 1024;
}