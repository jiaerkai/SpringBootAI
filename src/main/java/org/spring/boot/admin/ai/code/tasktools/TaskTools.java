package org.spring.boot.admin.ai.code.tasktools;

import java.util.List;

import org.springframework.stereotype.Component;

import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class TaskTools {
	
	// 单个任务下发
    @Tool(name = "任务下发")
    public TaskInfo sendTask(TaskInfo task) {
        log.info("===== 开始下发任务 =====");
        log.info("责任人：{}", task.getName());
        log.info("任务：{}", task.getTaskName());
        log.info("要求：{}", task.getRequire());
        log.info("时间：{}", task.getDate());
        log.info("任务下发成功！");
        return task;
    }

    // 批量下发（你最需要的）
    @Tool(name = "批量任务下发")
    public List<TaskInfo> sendTaskBatch(List<TaskInfo> taskList) {
        log.info("===== 批量下发任务，总数：{} =====", taskList.size());
        
        for (TaskInfo task : taskList) {
            log.info("→ 责任人：{} | 任务：{} | 截止时间：{}",
                    task.getName(),
                    task.getTaskName(),
                    task.getDate());
            
            // 你可以在这里：
            // 1. 存数据库
            // 2. 调用其他接口
            // 3. 发企业微信/钉钉
            // 4. 生成待办
        }
        log.info("taskList:{}",taskList);
        return taskList;
    }

}
