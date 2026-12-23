package org.spring.boot.admin.ai.code.rag.config;

import lombok.Data;

/**
 * RAG 检索参数配置。
 *
 * <p>对应 application.properties 中的 {@code rag.retrieval.*}。</p>
 *
 * 作者：贾二凯
 * 2026年12月22日
 */
@Data
public class Retrieval {

    /**
     * 向量语义召回阶段最多返回的记录数量。
     *
     * <p>注意：当前关键词兜底结果在向量 TopK 截取之后继续合并，
     * 因此最终上下文条数可能超过该配置值。</p>
     */
    private int topK = 3;

    /**
     * 向量相似度阈值，当前按余弦相似度判断，配置范围通常为 0~1。
     * 低于该阈值的向量结果不会进入语义召回集合。
     */
    private double scoreThreshold = 0.55;
}
