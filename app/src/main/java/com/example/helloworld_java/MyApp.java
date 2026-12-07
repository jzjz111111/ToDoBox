package com.example.helloworld_java;

import android.app.Application;

import com.baidu.location.LocationClient;
import com.baidu.mapapi.SDKInitializer;
import com.example.helloworld_java.reminder.NotificationHelper;
import com.example.helloworld_java.reminder.ReminderScheduler;

/**
 * 进程级入口：进程每次被创建（用户打开、系统为广播拉起）都会先走这里。
 *
 * <p>所以放在这里的两件事，等于“每次进程活过来都自愈一次”：</p>
 * <ol>
 *   <li>创建通知渠道 —— 渠道属于应用级资源，不该依赖某个界面是否打开过；</li>
 *   <li>重排所有未来提醒 —— 闹钟可能被系统清理、被 ROM 冻结、被覆盖安装取消，
 *       重排一次就恢复了。</li>
 * </ol>
 */
public class MyApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        NotificationHelper.createNotificationChannel(this);
        ReminderScheduler.rescheduleAll(this);

        SDKInitializer.setAgreePrivacy(this, true);
        LocationClient.setAgreePrivacy(true);
        SDKInitializer.initialize(this);
    }
}
