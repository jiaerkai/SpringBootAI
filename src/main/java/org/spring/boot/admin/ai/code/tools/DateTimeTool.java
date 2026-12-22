package org.spring.boot.admin.ai.code.tools;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * 内置工具：获取当前日期时间
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class DateTimeTool {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm:ss");

    /**
     * 返回当前日期时间文本
     */
    public String currentTime() {
        String now = LocalDateTime.now().format(FORMATTER);
        log.info("工具[时间]调用结果:{}", now);
        return now;
    }
}
