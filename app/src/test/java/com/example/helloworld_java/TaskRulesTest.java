package com.example.helloworld_java;

import static org.junit.Assert.assertEquals;

import com.example.helloworld_java.domain.TaskRules;

import org.junit.Test;

import java.util.Date;

/**
 * 业务规则的单元测试：以前这些规则写在对话框里，没法单独测。
 *
 * <p>改造后规则返回的是字符串资源 ID，所以断言从“等于某句中文”变成
 * “等于某个资源 ID” —— 文案改了、翻译了，测试都不用动。</p>
 */
public class TaskRulesTest {

    @Test
    public void 标题为空或全空格时给出错误() {
        assertEquals(R.string.message_title_empty, TaskRules.validateTitle(null));
        assertEquals(R.string.message_title_empty, TaskRules.validateTitle(""));
        assertEquals(R.string.message_title_empty, TaskRules.validateTitle("   "));
    }

    @Test
    public void 标题正常时通过() {
        assertEquals(TaskRules.NO_ERROR, TaskRules.validateTitle("买菜"));
    }

    @Test
    public void 提醒时间必须晚于现在() {
        Date now = new Date(1_000_000L);

        assertEquals(TaskRules.NO_ERROR, TaskRules.validateReminderTime(null, now));
        assertEquals(TaskRules.NO_ERROR,
                TaskRules.validateReminderTime(new Date(now.getTime() + 1000L), now));
        assertEquals(R.string.message_reminder_in_past,
                TaskRules.validateReminderTime(new Date(now.getTime() - 1000L), now));
        assertEquals(R.string.message_reminder_in_past,
                TaskRules.validateReminderTime(now, now));
    }
}
