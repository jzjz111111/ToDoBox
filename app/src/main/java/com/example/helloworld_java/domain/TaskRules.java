package com.example.helloworld_java.domain;

import java.util.Date;

/**
 * 待办的业务规则（纯 Java，不依赖 Android，可以在单元测试里直接跑）。
 *
 * <p>以前“标题不能为空”“提醒时间不能早于现在”写在对话框的回调里，
 * 换个入口创建任务就得抄一遍。规则集中到这里之后，界面只负责把错误文案显示出来。</p>
 */
public final class TaskRules {

    private TaskRules() {
    }

    /** @return 错误文案；校验通过返回 null */
    public static String validateTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return "请输入任务标题";
        }
        return null;
    }

    /** @return 错误文案；时间合法（或没设置提醒）返回 null */
    public static String validateReminderTime(Date reminderTime, Date now) {
        if (reminderTime == null) {
            return null;
        }
        if (now != null && !reminderTime.after(now)) {
            return "提醒时间不能早于当前时间";
        }
        return null;
    }
}
