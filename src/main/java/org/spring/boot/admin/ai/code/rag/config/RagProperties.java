package org.spring.boot.admin.ai.code.rag.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RAG 向量检索配置绑定
 * 对应 application.properties 中 rag.* 与 spring.data.redis.*
 *
 * 作者：贾二凯
 */
@Data
@Component
@ConfigurationProperties(prefix = "rag")
public class RagProperties {

    /**
     * 向量化配置
     */
    private Embedding embedding = new Embedding();

    /**
     * 检索配置
     */
    private Retrieval retrieval = new Retrieval();
}
