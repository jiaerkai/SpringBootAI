package org.spring.boot.admin.ai.code.rag.retrieval;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.spring.boot.admin.ai.code.rag.config.RagProperties;
import org.spring.boot.admin.ai.code.rag.embedding.EmbeddingService;
import org.spring.boot.admin.ai.code.rag.store.VectorItem;
import org.spring.boot.admin.ai.code.rag.store.VectorStoreRepository;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import lombok.extern.slf4j.Slf4j;

/**
 * 向量检索器。
 *
 * <p>当前检索由两部分组成：</p>
 * <ol>
 *     <li>语义召回：把用户问题向量化，与 Redis 中的向量逐条计算余弦相似度；</li>
 *     <li>关键词兜底：通过整段包含和 2~3 字片段重叠匹配手机号、姓名、编号等字面内容。</li>
 * </ol>
 *
 * <p>语义结果先放入有序 Map，关键词结果通过 putIfAbsent 追加。
 * 因此同一 ID 已被语义命中时，不会被关键词的固定分数覆盖。</p>
 *
 * <p>当前实现是内存中的暴力检索，需要读取分类下全部 item，
 * 适合数据量较小的场景；数据量显著增长后可迁移到 Redis 向量索引、
 * Milvus、PGVector 等专门的向量检索方案。</p>
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class VectorRetriever {

    private final EmbeddingService embeddingService;
    private final VectorStoreRepository storeRepository;
    private final RagProperties ragProperties;

    public VectorRetriever(
            EmbeddingService embeddingService,
            VectorStoreRepository storeRepository,
            RagProperties ragProperties) {
        this.embeddingService = embeddingService;
        this.storeRepository = storeRepository;
        this.ragProperties = ragProperties;
    }

    /**
     * 按分类检索知识条目。
     *
     * @param category 知识分类，例如 lost
     * @param query    用户当前问题
     * @return 合并去重后的检索结果；没有候选数据时返回空集合
     */
    public List<RetrievedItem> search(String category, String query) {
        // 从 Redis 读取该分类的全部候选条目
        List<VectorItem> candidates =
                storeRepository.listByCategory(category);

        if (ObjectUtils.isEmpty(candidates)) {
            return new ArrayList<>();
        }

        // 使用 LinkedHashMap 保留语义召回的排序顺序，并按 ID 去重
        Map<String, RetrievedItem> merged = new LinkedHashMap<>();

        // 1. 语义召回：Embedding 服务异常时降级到关键词匹配
        try {
            float[] queryVector = embeddingService.embed(query);

            double threshold =
                    ragProperties.getRetrieval().getScoreThreshold();
            int topK = ragProperties.getRetrieval().getTopK();

            candidates.stream()
                    // 为每条候选计算余弦相似度
                    .map(item -> new RetrievedItem(
                            item,
                            cosine(queryVector, item.getVector())
                    ))
                    // 过滤低于相似度阈值的结果
                    .filter(item -> item.getScore() >= threshold)
                    // 按相似度降序排列
                    .sorted(Comparator.comparingDouble(
                            RetrievedItem::getScore
                    ).reversed())
                    // 语义阶段最多保留 topK 条
                    .limit(topK)
                    // 按 ID 放入结果 Map
                    .forEach(item -> merged.put(item.getId(), item));
        } catch (Exception e) {
            log.warn("语义召回失败，降级为关键词兜底: {}",
                    e.getMessage());
        }

        // 2. 关键词兜底：处理手机号、姓名、编号、型号等精确字面匹配
        //    putIfAbsent 保证已经被语义召回的条目不会被关键词分数覆盖
        candidates.stream()
                .filter(item -> keywordMatch(item, query))
                .forEach(item -> merged.putIfAbsent(
                        item.getId(),
                        new RetrievedItem(item, 0.5)
                ));

        return new ArrayList<>(merged.values());
    }

    /**
     * 将检索结果拼接成发送给大模型的资料上下文。
     *
     * @param items 检索结果
     * @return 编号后的资料文本；没有结果时返回空字符串
     */
    public String buildContext(List<RetrievedItem> items) {
        if (ObjectUtils.isEmpty(items)) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < items.size(); i++) {
            sb.append("【资料")
                    .append(i + 1)
                    .append("】")
                    .append(items.get(i).getContent())
                    .append("\n");
        }

        return sb.toString().trim();
    }

    /**
     * 计算两个向量的余弦相似度。
     *
     * @param a 向量 A
     * @param b 向量 B
     * @return 相似度；向量为空、长度不一致或模长为 0 时返回 -1
     */
    private double cosine(float[] a, float[] b) {
        if (a == null
                || b == null
                || a.length == 0
                || a.length != b.length) {
            return -1;
        }

        double dot = 0;
        double normA = 0;
        double normB = 0;

        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        if (normA == 0 || normB == 0) {
            return -1;
        }

        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /**
     * 判断关键词是否匹配。
     *
     * <p>当前有两种匹配方式：</p>
     * <ol>
     *     <li>归一化后的完整文本互相包含；</li>
     *     <li>查询生成的 2~3 字片段中，达到一定比例出现在记录文本中。</li>
     * </ol>
     *
     * @param item 候选知识条目
     * @param query 用户查询文本
     * @return 命中返回 true，否则返回 false
     */
    private boolean keywordMatch(VectorItem item, String query) {
        String q = normalize(query);

        // 空查询不参与关键词判断，避免无意义匹配全部条目
        if (q.isEmpty()) {
            return true;
        }

        String text = normalize(item.getContent());

        // 查询整体包含在记录中，或记录整体包含在查询中
        if (text.contains(q) || q.contains(text)) {
            return true;
        }

        List<String> grams = nGrams(q);
        if (grams.isEmpty()) {
            return false;
        }

        long hit = grams.stream()
                .filter(text::contains)
                .count();

        // 命中片段数达到全部片段数的 30% 即认为匹配
        return (double) hit / grams.size() >= 0.3;
    }

    /**
     * 归一化文本：转小写、去除常见标点符号和部分停用词。
     *
     * @param text 原始文本
     * @return 归一化后的文本；入参为空时返回空字符串
     */
    private String normalize(String text) {
        if (ObjectUtils.isEmpty(text)) {
            return "";
        }

        return text.toLowerCase()
                .replaceAll(
                        "[\\s,，、/\\\\|；;：:（）()【】\\[\\]“”\"'!?！？.。]",
                        ""
                )
                .replaceAll(
                        "的|和|与|在|是|了|我|有|一下|请问|查询|记录",
                        ""
                );
    }

    /**
     * 生成查询文本的 2 字和 3 字连续片段。
     *
     * <p>例如 {@code 黑色大衣} 会生成：
     * 黑色、色大、大衣、黑色大、色大衣。</p>
     *
     * @param text 归一化后的查询文本
     * @return 二字和三字滑动窗口片段；文本长度小于 2 时返回空集合
     */
    private List<String> nGrams(String text) {
        List<String> grams = new ArrayList<>();

        if (text.length() < 2) {
            return grams;
        }

        for (int n = 2; n <= 3; n++) {
            for (int i = 0; i + n <= text.length(); i++) {
                grams.add(text.substring(i, i + n));
            }
        }

        return grams;
    }
}
