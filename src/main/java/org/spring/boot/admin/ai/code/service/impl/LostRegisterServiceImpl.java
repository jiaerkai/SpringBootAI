package org.spring.boot.admin.ai.code.service.impl;

import java.util.List;

import org.spring.boot.admin.ai.code.dao.LostRegisterDao;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class LostRegisterServiceImpl implements LostRegisterService {

    private final LostRegisterDao lostRegisterDao;

    public LostRegisterServiceImpl(LostRegisterDao lostRegisterDao) {
        this.lostRegisterDao = lostRegisterDao;
    }

    /**
     * 保存失物登记记录
     */
    @Override
    public void add(LostRegisterEntity lostRegister) throws Exception {
        lostRegisterDao.add(lostRegister);
    }

    /**
     * 拉取全部失物记录
     */
    @Override
    public List<LostRegisterEntity> listAll() throws Exception {
        return lostRegisterDao.listAll();
    }
}
