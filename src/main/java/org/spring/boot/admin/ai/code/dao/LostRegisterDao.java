package org.spring.boot.admin.ai.code.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;

/**
 * 失物信息操作
 *
 * 作者：贾二凯
 */
@Mapper
public interface LostRegisterDao {

    /**
     * 保存
     */
    public void add(LostRegisterEntity lostRegister) throws Exception;

    /**
     * 按关键字模糊查询失物记录（姓名/电话/物品名/特征）
     */
    public List<LostRegisterEntity> searchByKeyword(@Param("keyword") String keyword) throws Exception;

}
