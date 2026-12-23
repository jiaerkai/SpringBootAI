package org.spring.boot.admin.ai.code.rag.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RAG 向量检索配置。
 *
 * <p>只绑定 application.properties 中以 {@code rag} 开头的自定义配置，
 * 例如向量模型地址、维度、TopK 和相似度阈值。</p>
 *
 * <p>Redis 连接参数使用 Spring Boot 标准的
 * {@code spring.data.redis.*} 配置，并由 Spring Boot 自动创建
 * RedisConnectionFactory、RedisTemplate 等组件；本类不负责绑定 Redis 连接信息。</p>
 *
 * 作者：贾二凯
 */
@Data
@Component
@ConfigurationProperties(prefix = "rag")
public class RagProperties {

    /**
     * Embedding 向量化模型配置。
     */
    private Embedding embedding = new Embedding();

    /**
     * 向量检索参数配置。
     */
    private Retrieval retrieval = new Retrieval();
}
