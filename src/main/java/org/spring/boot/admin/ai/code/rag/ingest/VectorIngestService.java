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
 * 失物记录向量写入与重建服务。
 *
 * <p>当前知识来源是 MySQL 中的失物登记记录。单条记录在登记入库成功后写入；
 * 应用启动完成后会清空旧的 lost 向量分类，并根据 MySQL 全量数据重建索引。</p>
 *
 * <p>向量生成或 Redis 写入失败时只记录日志，不向上抛出异常，
 * 因此不会回滚已经成功的 MySQL 登记业务。失败数据可在下次启动重建时补偿。</p>
 *
 * 作者：贾二凯
 */
@Slf4j
@Service
public class VectorIngestService {

    /**
     * 当前只使用 lost 分类。
     */
    private static final String CATEGORY_LOST = "lost";

    private final EmbeddingService embeddingService;
    private final VectorStoreRepository storeRepository;
    private final LostRegisterService lostRegisterService;

    public VectorIngestService(
            EmbeddingService embeddingService,
            VectorStoreRepository storeRepository,
            LostRegisterService lostRegisterService) {
        this.embeddingService = embeddingService;
        this.storeRepository = storeRepository;
        this.lostRegisterService = lostRegisterService;
    }

    /**
     * 应用启动完成后自动重建失物向量索引。
     *
     * <p>监听 ApplicationReadyEvent，因此不会阻塞 Spring 容器初始化；
     * 但当前监听器是同步执行的，重建期间仍会占用启动完成后的事件处理线程。</p>
     */
    @EventListener(ApplicationReadyEvent.class)
    public void rebuildOnStartup() {
        rebuildLostIndex();
    }

    /**
     * 将单条失物记录向量化并写入 Redis。
     *
     * <p>该方法设计为不影响主业务：任何异常都会被捕获并记录日志。</p>
     *
     * @param entity 已完成 MySQL 入库且主键已回填的失物实体
     */
    public void ingestLost(LostRegisterEntity entity) {
        try {
            // 拼接用于向量化和模型检索的完整文本
            String content = buildLostContent(entity);

            // 调用 Embedding 模型生成向量
            float[] vector = embeddingService.embed(content);

            VectorItem item = new VectorItem();
            item.setId(String.valueOf(entity.getId()));
            item.setCategory(CATEGORY_LOST);
            item.setContent(content);
            item.setSource(
                    "登记人：" + safe(entity.getUsername())
                            + "，电话：" + safe(entity.getPhone())
            );
            item.setVector(vector);

            // 写入 item JSON，并把 ID 加入分类集合
            storeRepository.save(item);

            log.info("失物记录向量写入成功, id={}", entity.getId());
        } catch (Exception e) {
            // 向量写入失败不影响 MySQL 登记结果；启动全量重建可再次尝试
            log.error("失物记录向量写入失败, id={}", entity.getId(), e);
        }
    }

    /**
     * 清空 lost 分类并根据 MySQL 全量失物记录重建向量。
     *
     * <p>重建过程中逐条写入，单条失败不会中断其他记录；
     * 最终日志中的数量是 MySQL 查询到的记录数，不等同于成功写入数。</p>
     */
    public void rebuildLostIndex() {
        try {
            List<LostRegisterEntity> all =
                    lostRegisterService.listAll();

            // 先清空旧索引，避免已删除或内容变更后的旧向量残留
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
     * 拼接失物检索文本。
     *
     * @param entity 失物实体
     * @return 物品名称、特征、登记人和电话组成的文本
     */
    private String buildLostContent(LostRegisterEntity entity) {
        return "物品：" + safe(entity.getLostname())
                + "；特征：" + safe(entity.getLosttype())
                + "；登记人：" + safe(entity.getUsername())
                + "；电话：" + safe(entity.getPhone());
    }

    /**
     * 将空值转换为“无”，避免拼接出 null 字符串。
     *
     * @param value 原始字段值
     * @return 非空文本；为空时返回“无”
     */
    private String safe(String value) {
        return ObjectUtils.isEmpty(value) ? "无" : value;
    }
}
