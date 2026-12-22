package org.spring.boot.admin.ai.code.tools;

import java.util.List;
import java.util.stream.Collectors;

import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import lombok.extern.slf4j.Slf4j;

/**
 * 内置工具：按关键字查询已登记的失物记录
 *
 * 作者：贾二凯
 */
@Slf4j
@Component
public class LostQueryTool {

    private final LostRegisterService lostRegisterService;

    public LostQueryTool(LostRegisterService lostRegisterService) {
        this.lostRegisterService = lostRegisterService;
    }

    /**
     * 查询失物记录，返回给模型组织语言的文本
     */
    public String searchLost(String keyword) {
        try {
			log.info("工具[失物查询]关键字:{}", keyword);
			List<LostRegisterEntity> list = lostRegisterService.search(keyword);

			if (ObjectUtils.isEmpty(list)) {
			    return "未查询到与关键字【" + keyword + "】相关的失物记录。";
			}

			String detail = list.stream()
			        .map(item -> "物品：" + safe(item.getLostname())
			                + "，特征：" + safe(item.getLosttype())
			                + "，登记人：" + safe(item.getUsername())
			                + "，联系电话：" + safe(item.getPhone())
			                + "，登记时间：" + (item.getTime() == null ? "未知" : item.getTime()))
			        .collect(Collectors.joining("\n"));

			return "共查询到 " + list.size() + " 条失物记录：\n" + detail;
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return "查询异常";
		}
    }

    private String safe(String value) {
        return ObjectUtils.isEmpty(value) ? "无" : value;
    }
}
