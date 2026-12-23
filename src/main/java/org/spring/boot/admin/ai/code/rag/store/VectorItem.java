package org.spring.boot.admin.ai.code.rag.store;

import lombok.Data;

/**
 * 向量条目载体（存入 Redis 的一条知识）
 *
 * 作者：贾二凯
 */
@Data
public class VectorItem {

    /**
     * 条目唯一标识（失物记录 id / FAQ 编号）
     */
    private String id;

    /**
     * 分类：lost=失物记录，faq=业务问答
     */
    private String category;

    /**
     * 原始文本（参与召回的内容）
     */
    private String content;

    /**
     * 来源说明（可展示给用户，如登记人、FAQ 标题）
     */
    private String source;

    /**
     * 向量
     */
    private float[] vector;
}
