package org.spring.boot.admin.ai.code.rag.retrieval;

import org.spring.boot.admin.ai.code.rag.store.VectorItem;

import lombok.Data;

/**
 * 召回结果条目（带相似度得分）
 *
 * 作者：贾二凯
 */
@Data
public class RetrievedItem {

    /**
     * 条目唯一标识
     */
    private String id;

    /**
     * 分类：lost / faq
     */
    private String category;

    /**
     * 命中的原始文本
     */
    private String content;

    /**
     * 来源说明
     */
    private String source;

    /**
     * 相似度得分（余弦相似度，0~1）
     */
    private double score;

    public RetrievedItem(VectorItem item, double score) {
        this.id = item.getId();
        this.category = item.getCategory();
        this.content = item.getContent();
        this.source = item.getSource();
        this.score = score;
    }
}
