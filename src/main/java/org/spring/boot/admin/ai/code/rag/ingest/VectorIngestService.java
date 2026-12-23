package org.spring.boot.admin.ai.code.rag.ingest;

import java.util.List;

import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.rag.embedding.EmbeddingService;
import org.spring.boot.admin.ai.code.rag.store.VectorItem;
import org.spring.boot.admin.ai.code.rag.store.VectorStoreRepository;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import lombok.extern.slf4j.Slf4j;

/**
 * 向量写入服务：失物记录向量化后存入 Redis
 *
 * 作者：贾二凯
 */
@Slf4j
@Service
public class VectorIngestService {

    private static final String CATEGORY_LOST = "lost";

    private final EmbeddingService embeddingService;
    private final VectorStoreRepository storeRepository;
    private final LostRegisterService lostRegisterService;

    public VectorIngestService(EmbeddingService embeddingService,
                                VectorStoreRepository storeRepository,
                                LostRegisterService lostRegisterService) {
        this.embeddingService = embeddingService;
        this.storeRepository = storeRepository;
        this.lostRegisterService = lostRegisterService;
    }

    /**
     * 应用启动完成后，自动把 MySQL 全量失物记录重建到向量库
     */
    @EventListener(ApplicationReadyEvent.class)
    public void rebuildOnStartup() {
        rebuildLostIndex();
    }

    /**
     * 单条失物记录写入向量库（登记入库成功后调用）
     */
    public void ingestLost(LostRegisterEntity entity) {
        try {
            String content = buildLostContent(entity);
            float[] vector = embeddingService.embed(content);

            VectorItem item = new VectorItem();
            item.setId(String.valueOf(entity.getId()));
            item.setCategory(CATEGORY_LOST);
            item.setContent(content);
            item.setSource("登记人：" + safe(entity.getUsername()) + "，电话：" + safe(entity.getPhone()));
            item.setVector(vector);
            storeRepository.save(item);
            log.info("失物记录向量写入成功, id={}", entity.getId());
        } catch (Exception e) {
            // 向量化失败不影响主业务入库，仅记录日志
            log.error("失物记录向量写入失败, id={}", entity.getId(), e);
        }
    }

    /**
     * 清空 lost 分类并把 MySQL 现有记录全量重新写入向量库
     */
    public void rebuildLostIndex() {
        try {
            List<LostRegisterEntity> all = lostRegisterService.listAll();
            storeRepository.clearCategory(CATEGORY_LOST);
            if (ObjectUtils.isEmpty(all)) {
                log.info("无失物记录，失物向量索引初始化完成");
                return;
            }
            for (LostRegisterEntity entity : all) {
                ingestLost(entity);
            }
            log.info("失物向量索引重建完成，共 {} 条", all.size());
        } catch (Exception e) {
            log.error("失物向量索引重建失败", e);
        }
    }

    /**
     * 组装失物检索文本：物品名 + 特征 + 登记人 + 电话
     */
    private String buildLostContent(LostRegisterEntity entity) {
        return "物品：" + safe(entity.getLostname())
                + "；特征：" + safe(entity.getLosttype())
                + "；登记人：" + safe(entity.getUsername())
                + "；电话：" + safe(entity.getPhone());
    }

    private String safe(String value) {
        return ObjectUtils.isEmpty(value) ? "无" : value;
    }
}
