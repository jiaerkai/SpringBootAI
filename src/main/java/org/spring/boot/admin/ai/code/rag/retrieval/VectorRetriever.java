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
 * 向量检索器：语义召回 + 关键词兜底，合并去重
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class VectorRetriever {

    private final EmbeddingService embeddingService;
    private final VectorStoreRepository storeRepository;
    private final RagProperties ragProperties;

    public VectorRetriever(EmbeddingService embeddingService,
                            VectorStoreRepository storeRepository,
                            RagProperties ragProperties) {
        this.embeddingService = embeddingService;
        this.storeRepository = storeRepository;
        this.ragProperties = ragProperties;
    }

    /**
     * 统一检索入口：语义召回命中的优先，未命中部分由关键词兜底补齐
     *
     * @param category 分类：lost / faq
     * @param query    用户问题
     */
    public List<RetrievedItem> search(String category, String query) {
        List<VectorItem> candidates = storeRepository.listByCategory(category);
        if (ObjectUtils.isEmpty(candidates)) {
            return new ArrayList<>();
        }

        Map<String, RetrievedItem> merged = new LinkedHashMap<>();

        // 1. 语义召回（embedding 异常时降级，不影响关键词兜底）
        try {
            float[] queryVector = embeddingService.embed(query);
            double threshold = ragProperties.getRetrieval().getScoreThreshold();
            int topK = ragProperties.getRetrieval().getTopK();

            candidates.stream()
                    .map(item -> new RetrievedItem(item, cosine(queryVector, item.getVector())))
                    .filter(item -> item.getScore() >= threshold)
                    .sorted(Comparator.comparingDouble(RetrievedItem::getScore).reversed())
                    .limit(topK)
                    .forEach(item -> merged.put(item.getId(), item));
        } catch (Exception e) {
            log.warn("语义召回失败，降级为关键词兜底: {}", e.getMessage());
        }

        // 2. 关键词兜底（电话/姓名/物品名/特征的字面包含），不覆盖已语义命中的条目
        candidates.stream()
                .filter(item -> keywordMatch(item, query))
                .forEach(item -> merged.putIfAbsent(item.getId(), new RetrievedItem(item, 0.5)));

        return new ArrayList<>(merged.values());
    }

    /**
     * 把召回结果拼成给模型的上下文文本
     */
    public String buildContext(List<RetrievedItem> items) {
        if (ObjectUtils.isEmpty(items)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            sb.append("【资料").append(i + 1).append("】")
                    .append(items.get(i).getContent())
                    .append("\n");
        }
        return sb.toString().trim();
    }

    /**
     * 余弦相似度：向量长度不一致或全零返回 -1
     */
    private double cosine(float[] a, float[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) {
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
     * 关键词兜底：整串互相包含，或 2~3 字片段重叠率达标
     */
    private boolean keywordMatch(VectorItem item, String query) {
        String q = normalize(query);
        if (q.isEmpty()) {
            return true;
        }
        String text = normalize(item.getContent());
        if (text.contains(q) || q.contains(text)) {
            return true;
        }

        List<String> grams = nGrams(q);
        if (grams.isEmpty()) {
            return false;
        }
        long hit = grams.stream().filter(text::contains).count();
        return (double) hit / grams.size() >= 0.3;
    }

    /**
     * 归一化：去标点、空格、停用词，转小写
     */
    private String normalize(String text) {
        if (ObjectUtils.isEmpty(text)) {
            return "";
        }
        return text.toLowerCase()
                .replaceAll("[\\s,，、/\\\\|；;：:（）()【】\\[\\]“”\"'!?！？.。]", "")
                .replaceAll("的|和|与|在|是|了|我|有|一下|请问|查询|记录", "");
    }

    /**
     * 生成 2、3 字滑窗片段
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
