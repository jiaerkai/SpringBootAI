package org.spring.boot.admin.ai.code.utils;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class PromptFileLoader {

    private final ResourceLoader resourceLoader;

    public PromptFileLoader(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    /**
     * 读取 resources/prompt/xxx.txt
     * @param fileName 文件名，如 intention_prompt.txt
     * @return prompt文本
     */
    public String loadPrompt(String fileName) {
        Resource resource = resourceLoader.getResource("classpath:prompt/" + fileName);
        try {
            String text = resource.getContentAsString(StandardCharsets.UTF_8);
            return text.trim();
        } catch (Exception e) {
            log.error("读取提示词文件失败，fileName={}", fileName, e);
            throw new RuntimeException("读取prompt文件失败:" + fileName, e);
        }
    }
}
