package org.spring.boot.admin.ai.code.service;

import java.util.List;

import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;

public interface LostRegisterService {

    /**
     * 保存
     */
    public void add(LostRegisterEntity lostRegister) throws Exception;

    /**
     * 按关键字查询失物记录
     */
    public List<LostRegisterEntity> search(String keyword) throws Exception;

}
