package com.example.helloworld_java.app;

import android.app.Application;

import com.example.helloworld_java.data.platform.reminder.NotificationHelper;
import com.example.helloworld_java.data.platform.reminder.ReminderScheduler;
import com.example.helloworld_java.ui.theme.ThemeManager;

/**
 * 进程级入口：进程每次被创建（用户打开、系统为广播拉起）都会先走这里。
 *
 * <p>所以放在这里的两件事，等于“每次进程活过来都自愈一次”：</p>
 * <ol>
 *   <li>创建通知渠道 —— 渠道属于应用级资源，不该依赖某个界面是否打开过；</li>
 *   <li>重排所有未来提醒 —— 闹钟可能被系统清理、被 ROM 冻结、被覆盖安装取消，
 *       重排一次就恢复了。</li>
 * </ol>
 *
 * <p>这里刻意只做“轻、稳、和进程生死强相关”的事。
 * 百度地图 SDK 的初始化已经搬到 {@link com.example.helloworld_java.feature.location.BaiduMapInitializer}，
 * 只在真正打开地图页时执行 —— 因为本方法也会在“系统为发一条提醒广播而冷启动进程”时执行，
 * 在这里加载地图会让通知变慢，SDK 出错还会连带进程一起崩掉。</p>
 */
public class ToDoBoxApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // 明暗模式必须在任何界面创建之前定下来，否则会先按系统默认值画一遍再闪一下
        ThemeManager.applyNightMode(this);

        NotificationHelper.createNotificationChannel(this);
        NotificationHelper.createFocusChannel(this);
        ReminderScheduler.rescheduleAll(this);
    }
}
