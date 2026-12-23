package org.spring.boot.admin.ai.code.config.llm;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.spring.boot.admin.ai.code.config.llm.LlmService;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * 模型工厂（策略工厂）
 * Spring 启动时自动收集所有 LlmService 实现，按 code 存入 Map
 *
 * 作者：贾二凯
 */
@Component
public class LlmFactory {

    private final Map<String, LlmService> serviceMap = new HashMap<>();

    private final List<LlmService> services;

    public LlmFactory(List<LlmService> services) {
        this.services = services;
    }

    @PostConstruct
    public void init() {
        for (LlmService service : services) {
            serviceMap.put(service.getCode(), service);
        }
    }

    /**
     * 按 code 获取模型策略，找不到直接抛异常，不静默回退
     */
    public LlmService getByCode(String code) {
        LlmService service = serviceMap.get(code);
        if (service == null) {
            throw new IllegalArgumentException("不支持的模型编码: " + code);
        }
        return service;
    }

    /**
     * 判断 code 是否存在
     */
    public boolean contains(String code) {
        return code != null && serviceMap.containsKey(code);
    }

    /**
     * 所有已启用模型（前端下拉用）
     */
    public List<LlmService> allEnabled() {
        return services.stream().collect(Collectors.toList());
    }
}
