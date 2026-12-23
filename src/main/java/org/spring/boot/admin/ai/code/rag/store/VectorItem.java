package org.spring.boot.admin.ai.code.rag.store;

import lombok.Data;

/**
 * 存入 Redis 的一条 RAG 知识条目。
 *
 * <p>当前失物记录会把物品名称、特征、登记人和电话拼成 {@code content}，
 * 同时把完整向量保存在 {@code vector} 中。</p>
 *
 * 作者：贾二凯
 */
@Data
public class VectorItem {

    /**
     * 条目唯一标识。
     *
     * <p>失物场景使用 MySQL 失物记录主键的字符串形式。</p>
     */
    private String id;

    /**
     * 知识分类，例如当前使用的 {@code lost}。
     */
    private String category;

    /**
     * 参与向量化和模型上下文拼接的原始文本。
     */
    private String content;

    /**
     * 来源说明。
     *
     * <p>当前失物场景保存登记人和电话；实际生成模型上下文时使用的是 content，
     * 该字段更多用于来源展示或后续扩展。</p>
     */
    private String source;

    /**
     * 文本对应的 Embedding 向量。
     */
    private float[] vector;
}
