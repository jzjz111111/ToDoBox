package com.example.helloworld_java.data.platform.reminder;

import com.example.helloworld_java.domain.reminder.ReminderGateway;
import android.content.Context;
import android.content.Intent;

import com.example.helloworld_java.data.local.entity.TodoTask;

/**
 * {@link ReminderGateway} 的真实实现：把调用转给 {@link ReminderScheduler}
 * 和 {@link NotificationHelper}。
 *
 * <p>只持有 Application Context（不会泄漏 Activity），所有系统调用都在这里完成。</p>
 */
public class AndroidReminderGateway implements ReminderGateway {

    private final Context appContext;

    public AndroidReminderGateway(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void schedule(TodoTask task) {
        ReminderScheduler.schedule(appContext, task);
    }

    @Override
    public void cancel(int taskId) {
        ReminderScheduler.cancel(appContext, taskId);
    }

    @Override
    public boolean canScheduleExact() {
        return ReminderScheduler.canScheduleExact(appContext);
    }

    @Override
    public Intent buildPermissionIntent() {
        return ReminderScheduler.buildExactAlarmPermissionIntent(appContext);
    }

    @Override
    public void cancelShownNotification(int taskId) {
        NotificationHelper.cancelShownNotification(appContext, taskId);
    }
}
