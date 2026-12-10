package com.example.helloworld_java.data.platform.reminder;

import com.example.helloworld_java.domain.reminder.FocusPhaseGateway;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/**
 * {@link FocusPhaseGateway} 的 Android 实现：用 {@link AlarmManager} 排一个精确闹钟。
 *
 * <p>为什么不复用 {@code FocusViewModel} 里的 {@code Handler}：Handler 只在
 * 进程活着、且没有被系统冻结时才会准时回调。用户切到别的 App 或锁屏后，
 * 进程随时可能被冻结，25 分钟到了也没人执行回调。闹钟是系统级的，
 * 到点会拉起进程发广播 —— 这是“离开应用也能提醒”的唯一可靠方式。</p>
 *
 * <p>没有精确闹钟权限时的降级：用 {@code setAndAllowWhileIdle}，可能晚几分钟，
 * 但不会丢。权限判断复用 {@link ReminderScheduler#canScheduleExact(Context)}，
 * 保证项目里只有一处判断逻辑。</p>
 */
public class AndroidFocusPhaseGateway implements FocusPhaseGateway {

    /** 番茄钟提醒固定用这个 requestCode（同时只存在一个阶段提醒） */
    private static final int REQUEST_CODE = 7101;

    private static final String ACTION_PHASE_END =
            "com.example.helloworld_java.action.FOCUS_PHASE_END";
    private static final String EXTRA_WORK_PHASE = "extra_work_phase";
    private static final String EXTRA_LONG_BREAK = "extra_long_break";

    private final Context appContext;

    public AndroidFocusPhaseGateway(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void schedulePhaseEnd(long triggerAtWallMillis, boolean workPhase, boolean longBreak) {
        AlarmManager alarmManager =
                (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null || triggerAtWallMillis <= System.currentTimeMillis()) {
            return;
        }

        Intent intent = new Intent(appContext, FocusPhaseReceiver.class);
        intent.setAction(ACTION_PHASE_END);
        intent.putExtra(EXTRA_WORK_PHASE, workPhase);
        intent.putExtra(EXTRA_LONG_BREAK, longBreak);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(appContext, REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (ReminderScheduler.canScheduleExact(appContext)) {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtWallMillis, pendingIntent);
        } else {
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtWallMillis, pendingIntent);
        }
    }

    @Override
    public void cancelPhaseEnd() {
        AlarmManager alarmManager =
                (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        Intent intent = new Intent(appContext, FocusPhaseReceiver.class);
        intent.setAction(ACTION_PHASE_END);
        // FLAG_NO_CREATE：没排过就返回 null，不会凭空创建一个 PendingIntent
        PendingIntent pendingIntent = PendingIntent.getBroadcast(appContext, REQUEST_CODE, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }
}
