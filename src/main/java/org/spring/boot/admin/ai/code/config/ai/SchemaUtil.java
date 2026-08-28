package org.spring.boot.admin.ai.code.config.ai;

import org.springframework.stereotype.Component;

import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.chat.request.json.JsonBooleanSchema;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchema;
import dev.langchain4j.model.chat.request.json.JsonStringSchema;

@Component
public class SchemaUtil {

    /**
     * 失物登记 schema
     */
    public ResponseFormat lostRegisterResponseFormat() {
        JsonSchema jsonSchema = JsonSchema.builder()
                .name("LostRegisterOutPut")
                .rootElement(JsonObjectSchema.builder()
                        .addProperty("output", new JsonStringSchema())
                        .addProperty("username", new JsonStringSchema())
                        .addProperty("phone", new JsonStringSchema())
                        .addProperty("lostname", new JsonStringSchema())
                        .addProperty("losttype", new JsonStringSchema())
                        .addProperty("completed", new JsonBooleanSchema())
                        .required("output", "username", "phone", "lostname", "losttype", "completed")
                        .build())
                .build();
        return ResponseFormat.builder()
                .type(ResponseFormatType.JSON)
                .jsonSchema(jsonSchema)
                .build();
    }

    /**
     * 意图识别 schema
     */
    public ResponseFormat intentionResponseFormat() {
        JsonSchema jsonSchema = JsonSchema.builder()
                .name("IntentionOutput")
                .rootElement(JsonObjectSchema.builder()
                        .addProperty("intention", new JsonStringSchema())
                        .addProperty("output", new JsonStringSchema())
                        .required("intention", "output")
                        .build())
                .build();
        return ResponseFormat.builder()
                .type(ResponseFormatType.JSON)
                .jsonSchema(jsonSchema)
                .build();
    }
}
