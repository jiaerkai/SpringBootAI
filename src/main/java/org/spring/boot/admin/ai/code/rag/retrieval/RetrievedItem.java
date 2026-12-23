package org.spring.boot.admin.ai.code.rag.retrieval;

import org.spring.boot.admin.ai.code.rag.store.VectorItem;

import lombok.Data;

/**
 * 检索结果条目。
 *
 * <p>在原始 {@link VectorItem} 基础上增加本次检索的得分，
 * 用于排序、去重和构造模型上下文。</p>
 *
 * 作者：贾二凯
 */
@Data
public class RetrievedItem {

    /**
     * 条目唯一标识。
     */
    private String id;

    /**
     * 知识分类，例如当前使用的 lost。
     */
    private String category;

    /**
     * 命中的原始文本。
     */
    private String content;

    /**
     * 来源说明。
     */
    private String source;

    /**
     * 检索得分。
     *
     * <p>向量召回时为余弦相似度；关键词兜底命中时当前固定为 0.5。
     * 该分数主要用于结果排序和日志理解，不代表真实的语义相似度。</p>
     */
    private double score;

    /**
     * 基于原始向量条目和检索分数构造结果。
     *
     * @param item  原始知识条目
     * @param score 本次检索得分
     */
    public RetrievedItem(VectorItem item, double score) {
        this.id = item.getId();
        this.category = item.getCategory();
        this.content = item.getContent();
        this.source = item.getSource();
        this.score = score;
    }
}
