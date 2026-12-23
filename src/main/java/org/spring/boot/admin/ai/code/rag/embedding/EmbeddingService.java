package org.spring.boot.admin.ai.code.rag.embedding;

/**
 * 文本向量化抽象接口
 * 后续更换 embedding 模型只换实现，上层检索不受影响
 *
 * 作者：贾二凯
 */
public interface EmbeddingService {

    /**
     * 把一段文本转成向量
     *
     * @param text 原文
     * @return 浮点向量
     */
    float[] embed(String text);
}
