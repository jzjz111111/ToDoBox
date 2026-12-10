package com.example.helloworld_java.data.platform.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 番茄钟“阶段结束”闹钟的接收者。
 *
 * <p>它在什么情况下都会被系统调起：应用在前台、在后台、被冻结、甚至进程已被杀死。
 * 所以这里不能依赖任何内存里的计时状态，只根据 Intent 里带的两个布尔值
 * 决定弹哪条通知 —— 通知内容在排闹钟时就固定下来了。</p>
 */
public class FocusPhaseReceiver extends BroadcastReceiver {

    private static final String EXTRA_WORK_PHASE = "extra_work_phase";
    private static final String EXTRA_LONG_BREAK = "extra_long_break";

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean workPhase = intent.getBooleanExtra(EXTRA_WORK_PHASE, true);
        boolean longBreak = intent.getBooleanExtra(EXTRA_LONG_BREAK, false);
        // 只发通知，不查数据库、不做重活，直接在主线程完成即可
        NotificationHelper.sendFocusPhaseNotification(
                context.getApplicationContext(), workPhase, longBreak);
    }
}
