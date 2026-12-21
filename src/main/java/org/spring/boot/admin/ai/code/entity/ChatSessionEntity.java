package org.spring.boot.admin.ai.code.entity;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class ChatSessionEntity {

    /** 主键 */
    private Integer id;

    /** 会话id（memoryid） */
    private String memoryid;

    /** 所属用户 */
    private String username;

    /** 会话使用的模型编码 */
    private String modelCode;

    /** 会话标题 */
    private String label;

    /** 创建时间 */
    private LocalDateTime date;
}
