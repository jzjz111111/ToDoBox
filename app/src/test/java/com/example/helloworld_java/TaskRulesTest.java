package com.example.helloworld_java;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.helloworld_java.domain.TaskRules;

import org.junit.Test;

import java.util.Date;

/**
 * 业务规则的单元测试：以前这些规则写在对话框里，没法单独测。
 */
public class TaskRulesTest {

    @Test
    public void 标题为空或全空格时给出错误() {
        assertEquals("请输入任务标题", TaskRules.validateTitle(null));
        assertEquals("请输入任务标题", TaskRules.validateTitle(""));
        assertEquals("请输入任务标题", TaskRules.validateTitle("   "));
    }

    @Test
    public void 标题正常时通过() {
        assertNull(TaskRules.validateTitle("买菜"));
    }

    @Test
    public void 提醒时间必须晚于现在() {
        Date now = new Date(1_000_000L);

        assertNull(TaskRules.validateReminderTime(null, now));
        assertNull(TaskRules.validateReminderTime(new Date(now.getTime() + 1000L), now));
        assertEquals("提醒时间不能早于当前时间",
                TaskRules.validateReminderTime(new Date(now.getTime() - 1000L), now));
        assertEquals("提醒时间不能早于当前时间",
                TaskRules.validateReminderTime(now, now));
    }
}
