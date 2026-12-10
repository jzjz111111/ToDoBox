package com.example.helloworld_java.data.platform.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.example.helloworld_java.data.repository.RoomTaskRepository;
import com.example.helloworld_java.domain.model.TaskItem;

import java.util.Date;
import java.util.List;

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
    public static void schedule(Context context, TaskItem task) {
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

    /** 取消一条任务已排的定时器。任务被删除或已完成时调用。 */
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
     * 自愈：把数据库里所有“未来的提醒”重新排一遍。
     *
     * <p>什么时候需要它：</p>
     * <ul>
     *   <li>App 每次进程启动（用户手动打开、系统拉起）；</li>
     *   <li>App 被覆盖安装后（安装更新会取消该应用所有已排闹钟）；</li>
     *   <li>被系统或 ROM 清理过闹钟之后（例如“强行停止”、省电策略）；</li>
     *   <li>手机重启后（{@link BootReceiver}）。</li>
     * </ul>
     *
     * <p>里面要查数据库，属于阻塞操作，所以固定放在后台线程，绝不占用主线程。</p>
     */
    public static void rescheduleAll(Context context) {
        new Thread(() -> rescheduleAllBlocking(context), "reschedule-reminders").start();
    }

    /**
     * 重排的“同步版”：自己不开线程，由调用方决定放在哪个后台线程里。
     *
     * <p>为什么要把同步版暴露出来：广播接收器（如 {@link BootReceiver}）必须在
     * {@code goAsync()} 拿到的线程里完成工作，它需要的是“干完活再返回”的同步方法，
     * 而不是一个自己开线程、立刻返回的版本。重排逻辑只有这一份实现，
     * 两个入口共用，避免以后改了这里忘了那里。</p>
     */
    public static void rescheduleAllBlocking(Context context) {
        final Context appContext = context.getApplicationContext();
        List<TaskItem> tasks = RoomTaskRepository.getInstance(appContext)
                .getFutureRemindersBlocking(new Date());
        for (TaskItem task : tasks) {
            schedule(appContext, task);
        }
    }

    /**
     * 构造闹钟要发的广播。
     *
     * <p>requestCode 用 taskId：不同任务用不同 requestCode，闹钟之间不会互相覆盖；
     * 同一个任务更新提醒时间，因为 Intent 和 requestCode 都相同，会被
     * FLAG_UPDATE_CURRENT 覆盖成新的时间。</p>
     */
    private static PendingIntent buildPendingIntent(Context context, TaskItem task,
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
