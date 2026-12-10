package com.example.helloworld_java.feature.settings;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.os.LocaleListCompat;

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
    private TextView tvLanguageValue;

    /** 语言对话框里的三个选项，顺序与 {@link #applyLanguage(int)} 对应 */
    private static final int LANG_FOLLOW_SYSTEM = 0;
    private static final int LANG_CHINESE = 1;
    private static final int LANG_ENGLISH = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        tvExactStatus = findViewById(R.id.tv_exact_status);
        tvNotificationStatus = findViewById(R.id.tv_notification_status);
        tvLanguageValue = findViewById(R.id.tv_language_value);
        TextView tvVersion = findViewById(R.id.tv_version);
        tvVersion.setText(getVersionName());

        findViewById(R.id.row_language).setOnClickListener(v -> showLanguageDialog());
        findViewById(R.id.row_exact_alarm).setOnClickListener(v -> openExactAlarmSettings());
        findViewById(R.id.row_notification).setOnClickListener(v -> openNotificationSettings());
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 用户可能刚从系统设置页返回，每次回到前台都重新读一次状态
        refreshStatus();
        refreshLanguageValue();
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

    /* ---------------- 语言切换 ---------------- */

    private void refreshLanguageValue() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        if (locales.isEmpty()) {
            // 空列表 = 没有单独设置，跟随系统
            tvLanguageValue.setText(R.string.language_follow_system);
            return;
        }
        String tag = locales.toLanguageTags();
        if (tag.startsWith("zh")) {
            tvLanguageValue.setText(R.string.language_zh);
        } else if (tag.startsWith("en")) {
            tvLanguageValue.setText(R.string.language_en);
        } else {
            tvLanguageValue.setText(tag);
        }
    }

    private void showLanguageDialog() {
        CharSequence[] items = {
                getString(R.string.language_follow_system),
                getString(R.string.language_zh),
                getString(R.string.language_en)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.language_dialog_title)
                .setSingleChoiceItems(items, currentLanguageIndex(), (dialog, which) -> {
                    applyLanguage(which);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int currentLanguageIndex() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        if (locales.isEmpty()) {
            return LANG_FOLLOW_SYSTEM;
        }
        String tag = locales.toLanguageTags();
        if (tag.startsWith("zh")) {
            return LANG_CHINESE;
        }
        if (tag.startsWith("en")) {
            return LANG_ENGLISH;
        }
        return LANG_FOLLOW_SYSTEM;
    }

    /**
     * 应用语言。
     *
     * <p>{@code AppCompatDelegate.setApplicationLocales} 会：</p>
     * <ol>
     *   <li>把选择持久化（Manifest 里 {@code autoStoreLocales=true} 打开时）；</li>
     *   <li>更新资源配置；</li>
     *   <li><b>自动重建当前 Activity</b>，让新语言立刻生效 —— 不需要手动 recreate。</li>
     * </ol>
     *
     * <p>传空列表表示“清除应用级设置，回到跟随系统”。</p>
     */
    private void applyLanguage(int which) {
        switch (which) {
            case LANG_CHINESE:
                AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags("zh-CN"));
                break;
            case LANG_ENGLISH:
                AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags("en"));
                break;
            case LANG_FOLLOW_SYSTEM:
            default:
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList());
                break;
        }
    }
}
