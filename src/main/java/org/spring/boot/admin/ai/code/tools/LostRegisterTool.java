package org.spring.boot.admin.ai.code.tools;

import org.spring.boot.admin.ai.code.entity.LostRegisterEntity;
import org.spring.boot.admin.ai.code.service.LostRegisterService;
import org.spring.boot.admin.ai.code.utils.ResponseResult;
import org.springframework.stereotype.Component;

import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class LostRegisterTool {
	
	private final LostRegisterService lostRegisterService;
	
	public LostRegisterTool(LostRegisterService lostRegisterService) {
		this.lostRegisterService = lostRegisterService;
	}

	@Tool(value = "失物资料齐全后调用登记入库")
    public ResponseResult saveLostInfo(String username, String phone, String lostname, String losttype) {
        try {
			// 手机号简单校验
			if (!phone.matches("^1[3-9]\\d{9}$")) {
			    return ResponseResult.FAILED("手机号码格式错误");
			}
			// 业务入库
			LostRegisterEntity entity = new LostRegisterEntity();
			entity.setUsername(username);
			entity.setPhone(phone);
			entity.setLostname(lostname);
			entity.setLosttype(losttype);
			lostRegisterService.add(entity);
			return ResponseResult.SUCCESS("登记完成");
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return ResponseResult.FAILED("登记失败");
		}
    }

}
