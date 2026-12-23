package org.spring.boot.admin.ai.code.rag.embedding;

/**
 * 文本向量化服务抽象。
 *
 * <p>上层业务只依赖该接口，不直接依赖某个具体模型厂商或 HTTP 协议。
 * 后续更换 Embedding 供应商时，只需新增或替换实现类。</p>
 *
 * 作者：贾二凯
 */
public interface EmbeddingService {

    /**
     * 将一段文本转换为固定维度的浮点向量。
     *
     * @param text 待向量化的原文；为空时由实现类决定返回空数组或抛出异常
     * @return 文本对应的 Embedding 向量
     */
    float[] embed(String text);
}
