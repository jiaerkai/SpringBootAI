package org.spring.boot.admin.ai.code.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;

/**
 * 失物信息操作
 *
 * 作者：贾二凯
 */
@Mapper
public interface LostRegisterDao {

    /**
     * 保存失物登记记录
     */
    public void add(LostRegisterEntity lostRegister) throws Exception;

    /**
     * 拉取全部失物记录（应用启动时重建向量索引）
     */
    public List<LostRegisterEntity> listAll() throws Exception;

}
