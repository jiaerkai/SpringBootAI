package org.spring.boot.admin.ai.code.config.llm;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 多模型配置项绑定
 * 对应 application.properties 中 llm.models.* 配置
 * 新增模型只需在 properties 增加一项，无需改 Java 配置类
 *
 * 作者：贾二凯
 */
@Data
@Component
@ConfigurationProperties(prefix = "llm")
public class LlmModelProperties {

    /**
     * 模型清单
     */
    private List<ModelConfig> models = new ArrayList<>();

    @Data
    public static class ModelConfig {

        /**
         * 模型编码，前端传递的 model 值，如 1 / 2
         */
        private String code;

        /**有，有我
         * 模型展示名
         */
        private String name;

        /**
         * 是否在前端下拉中展示
         */
        private Boolean enabled = true;

        /**
         * 接口密钥
         */
        private String apiKey;

        /**
         * 接口地址（OpenAI 兼容模式）
         */
        private String baseUrl;

        /**
         * 模型名
         */
        private String modelName;

        /**
         * 温度
         */
        private Double temperature = 0.7;

        /**
         * 最大补全 token
         */
        private Integer maxCompletionTokens = 2048;

        /**
         * 是否支持 JSON Schema（结构化输出）
         */
        private Boolean jsonSchemaSupported = false;

        /**
         * 是否关闭深度思考（简单分类/结构化场景开启，避免 reasoning token 拖慢首字）
         */
        private Boolean disableThinking = false;
    }
}
