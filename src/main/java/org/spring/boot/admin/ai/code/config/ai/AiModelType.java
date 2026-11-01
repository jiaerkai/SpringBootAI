package org.spring.boot.admin.ai.code.config.ai;

/**
 * 模型类型枚举类
 * 
 * 作者：贾二凯
 */
public enum AiModelType {
	
	QWEN("1", "通义千问"),
    DEEPSEEK("2", "DeepSeek");

    private final String code;
    private final String desc;

    AiModelType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 由前端传的 code 转枚举
     */
    public static AiModelType fromCode(String code) {
    	
    	for (AiModelType item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
    	return AiModelType.QWEN;
    }
}
