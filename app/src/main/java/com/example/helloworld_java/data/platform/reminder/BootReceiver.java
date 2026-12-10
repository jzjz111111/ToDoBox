package com.example.helloworld_java.data.platform.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 开机后把数据库里所有未来提醒重新排一遍。
 *
 * <p>为什么需要它：{@link android.app.AlarmManager} 里排的定时器只存在内存中，
 * 关机就全没了。手机重启后如果没人重排，所有提醒都会永久失效。</p>
 *
 * <p>为什么必须用 {@code goAsync()}：{@code onReceive} 一返回，系统就认为
 * 这个广播处理完了，进程随时可能被回收。以前这里是“开个线程然后立刻返回”，
 * 线程还没查完数据库进程就可能被杀 → 闹钟一个都没排上。
 * {@code goAsync()} 返回的 {@code PendingResult} 相当于一张“还在干活”的凭证，
 * 只有调用 {@code finish()} 之后，系统才允许回收这个进程。</p>
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        boolean isBoot = Intent.ACTION_BOOT_COMPLETED.equals(action)
                || ACTION_QUICKBOOT_POWERON.equals(action);
        if (!isBoot) {
            return;
        }

        final Context appContext = context.getApplicationContext();
        final PendingResult pendingResult = goAsync();
        new Thread(() -> {
            try {
                // 重排逻辑只有 ReminderScheduler 一份实现，这里不重复写一遍
                ReminderScheduler.rescheduleAllBlocking(appContext);
            } catch (Exception e) {
                // 重排失败不影响开机流程；下次进程启动时 rescheduleAll 还会再自愈一次
            } finally {
                pendingResult.finish();
            }
        }, "boot-reschedule").start();
    }
}
