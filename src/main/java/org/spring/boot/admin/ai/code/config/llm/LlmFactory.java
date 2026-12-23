package org.spring.boot.admin.ai.code.config.llm;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * 大模型策略工厂。
 *
 * <p>Spring 启动时会把所有 {@link LlmService} 实现注入到 {@code services}，
 * 并在 {@link #init()} 中按照模型编码 {@code code} 建立映射。
 * 业务层只通过模型编码获取对应策略，不直接依赖具体模型实现类。</p>
 *
 * 作者：贾二凯
 */
@Component
public class LlmFactory {

    /**
     * 模型编码与模型策略的映射，例如 "1" -> 通义千问实现。
     */
    private final Map<String, LlmService> serviceMap = new HashMap<>();

    /**
     * Spring 注入的全部模型策略实现。
     */
    private final List<LlmService> services;

    public LlmFactory(List<LlmService> services) {
        this.services = services;
    }

    /**
     * 初始化模型编码映射。
     *
     * <p>每个模型实现的 {@code getCode()} 必须唯一；如果存在重复编码，
     * 后注册的实现会覆盖先注册的实现。</p>
     */
    @PostConstruct
    public void init() {
        for (LlmService service : services) {
            serviceMap.put(service.getCode(), service);
        }
    }

    /**
     * 根据模型编码获取模型策略。
     *
     * @param code 前端传入的模型编码
     * @return 对应的模型策略实现
     * @throws IllegalArgumentException 编码为空或找不到对应模型时抛出
     */
    public LlmService getByCode(String code) {
        LlmService service = serviceMap.get(code);
        if (service == null) {
            throw new IllegalArgumentException("不支持的模型编码: " + code);
        }
        return service;
    }

    /**
     * 判断指定模型编码是否已注册。
     *
     * @param code 模型编码
     * @return 编码非空且存在对应策略时返回 true
     */
    public boolean contains(String code) {
        return code != null && serviceMap.containsKey(code);
    }

    /**
     * 获取当前 Spring 容器中注册的全部模型策略。
     *
     * <p>当前方法没有额外的启用状态过滤；如果后续增加模型启用开关，
     * 应在这里或配置绑定层补充过滤逻辑。</p>
     *
     * @return 全部模型策略列表
     */
    public List<LlmService> allEnabled() {
        return services.stream().collect(Collectors.toList());
    }
}
