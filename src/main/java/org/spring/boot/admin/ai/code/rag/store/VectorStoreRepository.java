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
 * 基于 Redis 的向量条目存储仓库。
 *
 * <p>当前使用两类 key：</p>
 * <ul>
 *     <li>{@code rag:item:{category}:{id}}：String 类型，保存完整 VectorItem JSON；</li>
 *     <li>{@code rag:ids:{category}}：Set 类型，保存该分类下的全部条目 ID。</li>
 * </ul>
 *
 * <p>{@code rag:ids:{category}} 是分类 ID 目录，用于避免通过
 * {@code KEYS rag:item:{category}:*} 扫描整个 Redis key 空间。
 * 它不是向量索引，也不负责相似度计算。</p>
 *
 * <p>当前没有设置过期时间，也没有在新增、删除时使用 Lua 或事务保证
 * item 与 ids 两个 Redis 操作的原子性。</p>
 *
 * 作者：贾二凯
 */
@Slf4j
@Repository
public class VectorStoreRepository {

    /**
     * 单条知识 JSON 的 key 前缀。
     */
    private static final String ITEM_KEY = "rag:item:";

    /**
     * 分类 ID 集合的 key 前缀。
     */
    private static final String IDS_KEY = "rag:ids:";

    private final StringRedisTemplate redisTemplate;

    public VectorStoreRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 新增或覆盖一条知识条目，同时把 ID 加入分类集合。
     *
     * @param item 向量条目
     */
    public void save(VectorItem item) {
        String itemKey = ITEM_KEY + item.getCategory() + ":" + item.getId();
        String idsKey = IDS_KEY + item.getCategory();

        // 保存完整条目 JSON；相同 ID 再次写入时会覆盖旧值
        redisTemplate.opsForValue().set(itemKey, JSON.toJSONString(item));

        // SADD 对已存在的 ID 不会重复添加
        redisTemplate.opsForSet().add(idsKey, item.getId());
    }

    /**
     * 查询某个分类下的全部知识条目。
     *
     * <p>先从 IDs 集合取得 ID，再按 ID 逐个读取 item。
     * 如果某个 item 已被删除但 ID 仍残留在集合中，读取结果为空，
     * 该条会被过滤；当前方法不会主动清理残留 ID。</p>
     *
     * @param category 知识分类，例如 lost
     * @return 可反序列化的条目列表；没有 ID 或全部读取失败时返回空集合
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
     * 删除一条知识条目，并从分类 ID 集合中移除对应 ID。
     *
     * @param category 知识分类
     * @param id       条目 ID
     */
    public void remove(String category, String id) {
        redisTemplate.delete(ITEM_KEY + category + ":" + id);
        redisTemplate.opsForSet().remove(
                IDS_KEY + category,
                id
        );
    }

    /**
     * 清空某个分类的全部条目。
     *
     * <p>先读取分类 ID 集合，逐个删除 item，最后删除分类 IDs 集合。
     * 该方法主要用于启动时全量重建索引。</p>
     *
     * @param category 知识分类
     */
    public void clearCategory(String category) {
        Set<String> ids = redisTemplate.opsForSet()
                .members(IDS_KEY + category);

        if (!ObjectUtils.isEmpty(ids)) {
            ids.forEach(id -> redisTemplate.delete(
                    ITEM_KEY + category + ":" + id
            ));
        }

        redisTemplate.delete(IDS_KEY + category);
    }
}
