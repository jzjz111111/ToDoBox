package com.example.helloworld_java.data.platform.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.helloworld_java.data.repository.RoomTaskRepository;
import com.example.helloworld_java.domain.model.TaskItem;
import com.example.helloworld_java.data.platform.reminder.NotificationHelper;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Context appContext = context.getApplicationContext();
        int taskId = intent.getIntExtra("task_id", 0);
        String title = intent.getStringExtra("task_title");
        String description = intent.getStringExtra("task_description");
        PendingResult pendingResult = goAsync();
        new Thread(() -> {
            try {
                // 任务可能已被完成或删除，此时不再发送提醒
                TaskItem task = RoomTaskRepository.getInstance(appContext).getTaskByIdBlocking(taskId);
                if (task != null && !task.isCompleted()) {
                    NotificationHelper.sendNotification(appContext, title, description, taskId);
                }
            } catch (Exception ignored) {
            } finally {
                pendingResult.finish();
            }
        }).start();
    }
}
