package com.example.helloworld_java.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.example.helloworld_java.data.local.entity.TodoTask;

import java.util.Date;

/**
 * 提醒的“调度器”：唯一负责和 {@link AlarmManager} 打交道的地方。
 *
 * <p>以前排闹钟的代码和“发通知”的代码混在 {@link NotificationHelper} 里，
 * 权限检查又散落在对话框里。现在职责分开：</p>
 * <ul>
 *   <li>本类：判断权限、排闹钟、取消闹钟；</li>
 *   <li>{@link NotificationHelper}：只管把通知显示出来。</li>
 * </ul>
 *
 * <p>为什么权限判断要留在这里而不是删掉：Android 12（API 31）起，
 * 想用“精确闹钟”（到点准点响）必须由用户单独授权；没有这个权限时
 * 系统只允许“不精确闹钟”（可能晚几分钟）。所以这里做降级，而不是直接失败。</p>
 */
public final class ReminderScheduler {

    private ReminderScheduler() {
        // 工具类，不允许 new
    }

    /** 当前是否允许排“精确闹钟”。Android 12 以下永远为 true。 */
    public static boolean canScheduleExact(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
    }

    /** 跳转到系统“精确闹钟”授权的设置页 */
    public static Intent buildExactAlarmPermissionIntent(Context context) {
        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        intent.setData(Uri.parse("package:" + context.getPackageName()));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    /**
     * 为一条任务排提醒。
     *
     * <p>没有提醒时间、或提醒时间已经过去，直接不排。</p>
     */
    public static void schedule(Context context, TodoTask task) {
        Date reminderTime = task.getReminderTime();
        if (reminderTime == null || !reminderTime.after(new Date())) {
            return;
        }
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = buildPendingIntent(context, task, task.getTitle(),
                task.getDescription(), PendingIntent.FLAG_UPDATE_CURRENT);

        if (canScheduleExact(context)) {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, reminderTime.getTime(), pendingIntent);
        } else {
            // 没有精确闹钟权限：用不精确闹钟兜底，提醒会晚一点，但不会丢
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, reminderTime.getTime(), pendingIntent);
        }
    }

    /** 取消一条任务已排的闹钟。任务被删除或已完成时调用。 */
    public static void cancel(Context context, int taskId) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        // FLAG_NO_CREATE：没有排过就返回 null，不会凭空造一个 PendingIntent
        PendingIntent pendingIntent = buildPendingIntent(
                context, taskId, null, null, PendingIntent.FLAG_NO_CREATE);
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    /**
     * 构造闹钟要发的广播。
     *
     * <p>requestCode 用 taskId：不同任务用不同 requestCode，闹钟之间不会互相覆盖；
     * 同一个任务更新提醒时间，因为 Intent 和 requestCode 都相同，会被
     * FLAG_UPDATE_CURRENT 覆盖成新的时间。</p>
     */
    private static PendingIntent buildPendingIntent(Context context, TodoTask task,
                                                    String title, String description, int flags) {
        return buildPendingIntent(context, task.getId(), title, description, flags);
    }

    private static PendingIntent buildPendingIntent(Context context, int taskId,
                                                    String title, String description, int flags) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("task_id", taskId);
        if (title != null) {
            intent.putExtra("task_title", title);
        }
        if (description != null) {
            intent.putExtra("task_description", description);
        }
        return PendingIntent.getBroadcast(context, taskId, intent,
                flags | PendingIntent.FLAG_IMMUTABLE);
    }
}
