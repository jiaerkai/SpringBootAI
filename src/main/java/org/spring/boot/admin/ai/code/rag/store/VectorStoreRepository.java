package org.spring.boot.admin.ai.code.rag.store;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.ObjectUtils;

import com.alibaba.fastjson2.JSON;

import lombok.extern.slf4j.Slf4j;

/**
 * 向量仓储：基于 Redis 存取向量条目
 * key 设计：
 *   rag:item:{category}:{id}  条目 JSON
 *   rag:ids:{category}         该分类下全部 id 集合
 *
 * 作者：贾二凯
 */
@Slf4j
@Repository
public class VectorStoreRepository {

    private static final String ITEM_KEY = "rag:item:";
    private static final String IDS_KEY = "rag:ids:";

    private final StringRedisTemplate redisTemplate;

    public VectorStoreRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 保存或覆盖一条向量
     */
    public void save(VectorItem item) {
        String itemKey = ITEM_KEY + item.getCategory() + ":" + item.getId();
        String idsKey = IDS_KEY + item.getCategory();

        redisTemplate.opsForValue().set(itemKey, JSON.toJSONString(item));
        redisTemplate.opsForSet().add(idsKey, item.getId());
    }

    /**
     * 按分类取全部候选条目
     */
    public List<VectorItem> listByCategory(String category) {
        String idsKey = IDS_KEY + category;
        Set<String> ids = redisTemplate.opsForSet().members(idsKey);
        if (ObjectUtils.isEmpty(ids)) {
            return new ArrayList<>();
        }

        return ids.stream()
                .map(id -> ITEM_KEY + category + ":" + id)
                .map(redisTemplate.opsForValue()::get)
                .filter(json -> !ObjectUtils.isEmpty(json))
                .map(json -> JSON.parseObject(json, VectorItem.class))
                .collect(Collectors.toList());
    }

    /**
     * 删除一条向量
     */
    public void remove(String category, String id) {
        redisTemplate.delete(ITEM_KEY + category + ":" + id);
        redisTemplate.opsForSet().remove(IDS_KEY + category, id);
    }
    
    /**
     * 清空某个分类下的全部向量（重建索引前调用）
     */
    public void clearCategory(String category) {
        Set<String> ids = redisTemplate.opsForSet().members(IDS_KEY + category);
        if (!ObjectUtils.isEmpty(ids)) {
            ids.forEach(id -> redisTemplate.delete(ITEM_KEY + category + ":" + id));
        }
        redisTemplate.delete(IDS_KEY + category);
    }

}
