package com.example.helloworld_java.data.platform.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * App 被覆盖安装（升级）后，把所有提醒重新排一遍。
 *
 * <p>原因：Android 在应用被更新时会取消该应用已经排好的所有闹钟。
 * 如果不重排，用户升级一次 App，之前设的提醒就全没了。</p>
 */
public class PackageReplacedReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) {
            ReminderScheduler.rescheduleAll(context.getApplicationContext());
        }
    }
}
