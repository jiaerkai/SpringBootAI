package org.spring.boot.admin.ai.code.service.impl;

import java.util.List;

import org.spring.boot.admin.ai.code.dao.LostRegisterDao;
import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

@Service
@Transactional(rollbackFor = Exception.class)
public class LostRegisterServiceImpl implements LostRegisterService {

    private final LostRegisterDao lostRegisterDao;

    public LostRegisterServiceImpl(LostRegisterDao lostRegisterDao) {
        this.lostRegisterDao = lostRegisterDao;
    }

    /**
     * 保存
     */
    public void add(LostRegisterEntity lostRegister) throws Exception {
        lostRegisterDao.add(lostRegister);
    }

    /**
     * 按关键字查询
     */
    @Override
    public List<LostRegisterEntity> search(String keyword) throws Exception{
        return lostRegisterDao.searchByKeyword(ObjectUtils.isEmpty(keyword) ? null : keyword.trim());
    }
}
