package com.example.helloworld_java.domain;

import androidx.annotation.StringRes;

import com.example.helloworld_java.R;

import java.util.Date;

/**
 * 待办的业务规则（纯 Java，不依赖 Android，可以在单元测试里直接跑）。
 *
 * <p>以前“标题不能为空”“提醒时间不能早于现在”写在对话框的回调里，
 * 换个入口创建任务就得抄一遍。规则集中到这里之后，界面只负责把错误文案显示出来。</p>
 *
 * <p><b>为什么返回的是“字符串资源 ID”而不是一句话</b>：
 * 这里没有 Context，也不该有 —— 有了 Context 就绑死 Android，单元测试跑不了。
 * 返回 {@code R.string.xxx} 这种整数 ID，由界面层用当前语言翻译成文字，
 * 既保住了“纯 Java 可测试”，又不会把中文写死在业务规则里。</p>
 *
 * <p>{@code 0} 表示“校验通过、没有错误”。Android 的资源 ID 不会是 0，
 * 所以用它当哨兵值是安全的。</p>
 */
public final class TaskRules {

    /** 校验通过时返回的值：0 表示没有错误 */
    public static final int NO_ERROR = 0;

    private TaskRules() {
    }

    /** @return 错误文案的资源 ID；校验通过返回 {@link #NO_ERROR} */
    @StringRes
    public static int validateTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return R.string.message_title_empty;
        }
        return NO_ERROR;
    }

    /** @return 错误文案的资源 ID；时间合法（或没设置提醒）返回 {@link #NO_ERROR} */
    @StringRes
    public static int validateReminderTime(Date reminderTime, Date now) {
        if (reminderTime == null) {
            return NO_ERROR;
        }
        if (now != null && !reminderTime.after(now)) {
            return R.string.message_reminder_in_past;
        }
        return NO_ERROR;
    }
}
