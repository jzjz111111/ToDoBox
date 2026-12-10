package com.example.helloworld_java.domain.reminder;

import android.content.Intent;

import com.example.helloworld_java.data.local.entity.TodoTask;

/**
 * 提醒能力的抽象接口。
 *
 * <p><b>为什么要有这层接口</b>：{@code ReminderScheduler} 和 {@code NotificationHelper}
 * 都是 static 工具类，内部要 {@code Context} 才能拿到系统的 AlarmManager / NotificationManager。
 * 如果 ViewModel 直接调它们，ViewModel 就必须持有 Context（只能继承 AndroidViewModel），
 * 于是“业务逻辑”和“系统 API”绑死，单元测试里跑不起来（JVM 上没有 AlarmManager）。</p>
 *
 * <p>把“排提醒 / 取消提醒 / 查权限”抽成接口后：</p>
 * <ul>
 *   <li>ViewModel 只依赖接口，不知道背后是 AlarmManager 还是别的实现；</li>
 *   <li>测试时可以传一个只记录调用的假实现，验证“完成后有没有取消闹钟”这类行为；</li>
 *   <li>以后要换 WorkManager 或换成别的提醒方案，只改实现类，ViewModel 不动。</li>
 * </ul>
 *
 * <p>这种“把外部世界挡在接口后面”的做法叫<b>端口与适配器</b>（Ports &amp; Adapters），
 * 接口是端口，{@link AndroidReminderGateway} 是适配器。</p>
 */
public interface ReminderGateway {

    /** 为任务排一条提醒（没有提醒时间或时间已过则忽略） */
    void schedule(TodoTask task);

    /** 取消该任务已排的提醒 */
    void cancel(int taskId);

    /** 当前是否允许“精确闹钟” */
    boolean canScheduleExact();

    /** 跳转系统“精确闹钟”授权页的 Intent */
    Intent buildPermissionIntent();

    /** 撤掉通知栏里已经显示的那条通知 */
    void cancelShownNotification(int taskId);
}
