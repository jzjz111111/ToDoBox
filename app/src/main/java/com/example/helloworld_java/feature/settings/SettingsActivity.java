package com.example.helloworld_java.feature.settings;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;

import com.example.helloworld_java.R;
import com.example.helloworld_java.reminder.ReminderScheduler;

/**
 * 应用设置页。
 *
 * <p>原来这里只有一个“返回”按钮（文案还是“暂无信息”）。现在补上三类真正有用的设置：</p>
 * <ul>
 *   <li><b>精确提醒权限</b>：Android 12 起，不授权就只能用不精确闹钟，提醒会晚几分钟；</li>
 *   <li><b>通知权限</b>：用户一旦在系统里关掉通知，闹钟照响但看不到任何提示；</li>
 *   <li><b>关于</b>：版本号。</li>
 * </ul>
 *
 * <p>本页没有业务逻辑，只是“系统能力的入口 + 状态展示”，所以不引入 ViewModel：
 * 状态在 {@link #onResume()} 里读一次系统设置即可。</p>
 */
public class SettingsActivity extends AppCompatActivity {

    private TextView tvExactStatus;
    private TextView tvNotificationStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        tvExactStatus = findViewById(R.id.tv_exact_status);
        tvNotificationStatus = findViewById(R.id.tv_notification_status);
        TextView tvVersion = findViewById(R.id.tv_version);
        tvVersion.setText(getVersionName());

        findViewById(R.id.row_exact_alarm).setOnClickListener(v -> openExactAlarmSettings());
        findViewById(R.id.row_notification).setOnClickListener(v -> openNotificationSettings());
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 用户可能刚从系统设置页返回，每次回到前台都重新读一次状态
        refreshStatus();
    }

    private void refreshStatus() {
        boolean exactAllowed = ReminderScheduler.canScheduleExact(this);
        tvExactStatus.setText(exactAllowed ? R.string.status_allowed : R.string.status_not_allowed);

        boolean notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled();
        tvNotificationStatus.setText(
                notificationsEnabled ? R.string.status_allowed : R.string.status_turn_on);
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            // Android 12 以下没有“精确闹钟”这个概念，默认就是精确的
            Toast.makeText(this, R.string.exact_alarm_not_needed, Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(ReminderScheduler.buildExactAlarmPermissionIntent(this));
    }

    private void openNotificationSettings() {
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        startActivity(intent);
    }

    private String getVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return getString(R.string.unknown_version);
        }
    }
}
