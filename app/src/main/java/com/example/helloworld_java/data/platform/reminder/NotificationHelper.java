package com.example.helloworld_java.data.platform.reminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.helloworld_java.R;
import com.example.helloworld_java.app.MainActivity;

/**
 * 只负责“把一条通知显示出来”以及“撤掉已经显示的通知”。
 *
 * <p>闹钟的排列 / 取消已经搬到 {@link ReminderScheduler}，
 * 本类不再接触 {@link android.app.AlarmManager}。</p>
 */
public final class NotificationHelper {

    private static final String CHANNEL_ID = "TASK_REMINDER_CHANNEL";
    private static final String CHANNEL_NAME = "任务提醒";

    /** 番茄钟单独一条渠道：用户可以在系统设置里只关掉番茄提醒，而不影响任务提醒 */
    private static final String CHANNEL_ID_FOCUS = "FOCUS_PHASE_CHANNEL";

    /** 番茄钟通知的固定 id（同一时刻只会有一条阶段提醒） */
    private static final int NOTIFICATION_ID_FOCUS = 7101;

    private NotificationHelper() {
    }

    /** 创建通知渠道。Android 8 起，没有渠道的通知不会被显示。 */
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("任务到期提醒通知");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 500, 250, 500});
            channel.enableLights(true);
            channel.setLightColor(0xFF00FF00);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /** 创建番茄钟通知渠道（重要度 DEFAULT：到点提醒，但不强制打断用户） */
    public static void createFocusChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID_FOCUS,
                    context.getString(R.string.focus_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.focus_channel_description));
            channel.enableVibration(true);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * 弹出一条番茄钟阶段结束提醒。
     *
     * @param workPhase true = 刚结束工作（提醒去休息）；false = 刚结束休息（提醒开始下一个）
     * @param longBreak 仅 workPhase = true 时有意义：是否进入长休息
     */
    public static void sendFocusPhaseNotification(Context context,
                                                  boolean workPhase,
                                                  boolean longBreak) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        String title;
        String content;
        if (workPhase) {
            title = context.getString(R.string.notification_focus_break_title);
            content = context.getString(longBreak
                    ? R.string.notification_focus_break_long
                    : R.string.notification_focus_break_short);
        } else {
            title = context.getString(R.string.notification_focus_work_title);
            content = context.getString(R.string.notification_focus_work_text);
        }

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, NOTIFICATION_ID_FOCUS, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID_FOCUS)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle(title)
                        .setContentText(content)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(content))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .setDefaults(NotificationCompat.DEFAULT_ALL);
        manager.notify(NOTIFICATION_ID_FOCUS, builder.build());
    }

    /** 弹出一条任务提醒通知，点击后打开 MainActivity */
    public static void sendNotification(Context context, String title, String content, int taskId) {
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            return;
        }

        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra("task_id", taskId);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, taskId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("⏰ " + title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 500, 250, 500})
                .setDefaults(NotificationCompat.DEFAULT_SOUND);
        notificationManager.notify(taskId, builder.build());
    }

    /** 撤掉已经显示在通知栏里的那条通知（不影响闹钟本身） */
    public static void cancelShownNotification(Context context, int taskId) {
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.cancel(taskId);
        }
    }
}
