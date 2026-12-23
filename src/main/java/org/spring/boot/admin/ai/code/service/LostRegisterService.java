package org.spring.boot.admin.ai.code.service;

import java.util.List;

import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;

public interface LostRegisterService {

    /**
     * 保存失物登记记录
     */
    public void add(LostRegisterEntity lostRegister) throws Exception;

    /**
     * 拉取全部失物记录（应用启动时重建向量索引）
     */
    public List<LostRegisterEntity> listAll() throws Exception;

}
