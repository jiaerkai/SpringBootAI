package org.spring.boot.admin.ai.code.rag.config;

import lombok.Data;

/**
 * 检索配置
 * 
 * 作者：贾二凯
 * 2026年12月22日
 */
@Data
public class Retrieval {

    /**
     * 召回条数
     */
    private int topK = 3;

    /**
     * 相似度阈值（余弦相似度，0~1）
     */
    private double scoreThreshold = 0.55;
}
