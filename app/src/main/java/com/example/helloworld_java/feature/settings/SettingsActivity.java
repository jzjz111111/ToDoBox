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
import com.example.helloworld_java.data.platform.reminder.ReminderScheduler;
import com.example.helloworld_java.ui.theme.ThemeManager;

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
    private TextView tvThemeColorValue;
    private TextView tvNightModeValue;

    /** 语言对话框里的三个选项，顺序与 {@link #applyLanguage(int)} 对应 */
    private static final int LANG_FOLLOW_SYSTEM = 0;
    private static final int LANG_CHINESE = 1;
    private static final int LANG_ENGLISH = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        setContentView(R.layout.activity_settings);

        tvExactStatus = findViewById(R.id.tv_exact_status);
        tvNotificationStatus = findViewById(R.id.tv_notification_status);
        tvLanguageValue = findViewById(R.id.tv_language_value);
        tvThemeColorValue = findViewById(R.id.tv_theme_color_value);
        tvNightModeValue = findViewById(R.id.tv_night_mode_value);
        TextView tvVersion = findViewById(R.id.tv_version);
        tvVersion.setText(getVersionName());

        findViewById(R.id.row_language).setOnClickListener(v -> showLanguageDialog());
        findViewById(R.id.row_theme_color).setOnClickListener(v -> showThemeColorDialog());
        findViewById(R.id.row_night_mode).setOnClickListener(v -> showNightModeDialog());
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
        refreshThemeValues();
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

    /* ---------------- 主题色 / 明暗模式 ---------------- */

    private void refreshThemeValues() {
        tvThemeColorValue.setText(themeNameRes(ThemeManager.getAccent(this)));
        tvNightModeValue.setText(nightModeNameRes(ThemeManager.getNightMode(this)));
    }

    private int themeNameRes(int accent) {
        switch (accent) {
            case ThemeManager.ACCENT_BLUE:
                return R.string.theme_blue;
            case ThemeManager.ACCENT_PURPLE:
                return R.string.theme_purple;
            case ThemeManager.ACCENT_ORANGE:
                return R.string.theme_orange;
            case ThemeManager.ACCENT_TEAL:
            default:
                return R.string.theme_teal;
        }
    }

    private int nightModeNameRes(int mode) {
        switch (mode) {
            case ThemeManager.NIGHT_LIGHT:
                return R.string.night_light;
            case ThemeManager.NIGHT_DARK:
                return R.string.night_dark;
            case ThemeManager.NIGHT_FOLLOW_SYSTEM:
            default:
                return R.string.night_follow_system;
        }
    }

    private void showThemeColorDialog() {
        final int[] accents = {
                ThemeManager.ACCENT_TEAL,
                ThemeManager.ACCENT_BLUE,
                ThemeManager.ACCENT_PURPLE,
                ThemeManager.ACCENT_ORANGE
        };
        CharSequence[] items = new CharSequence[accents.length];
        int checked = 0;
        for (int i = 0; i < accents.length; i++) {
            items[i] = getString(themeNameRes(accents[i]));
            if (accents[i] == ThemeManager.getAccent(this)) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.theme_color_dialog_title)
                .setSingleChoiceItems(items, checked, (dialog, which) -> {
                    dialog.dismiss();
                    applyAccent(accents[which]);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * 换主题色：保存后重新拉起 MainActivity。
     *
     * <p>为什么必须重启界面：主题属性在 {@code setTheme()} 时就被解析进当前 Activity 了，
     * 运行中改不了。用 CLEAR_TASK 把任务栈清掉重开，用户看到的就是一整套新配色的界面。</p>
     */
    private void applyAccent(int accent) {
        if (accent == ThemeManager.getAccent(this)) {
            return;
        }
        ThemeManager.setAccent(this, accent);
        Toast.makeText(this, R.string.theme_restart_hint, Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, com.example.helloworld_java.app.MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private void showNightModeDialog() {
        final int[] modes = {
                ThemeManager.NIGHT_FOLLOW_SYSTEM,
                ThemeManager.NIGHT_LIGHT,
                ThemeManager.NIGHT_DARK
        };
        CharSequence[] items = new CharSequence[modes.length];
        int checked = 0;
        for (int i = 0; i < modes.length; i++) {
            items[i] = getString(nightModeNameRes(modes[i]));
            if (modes[i] == ThemeManager.getNightMode(this)) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.night_mode_dialog_title)
                .setSingleChoiceItems(items, checked, (dialog, which) -> {
                    dialog.dismiss();
                    // setDefaultNightMode 会自己重建当前界面，不需要手动 recreate
                    ThemeManager.setNightMode(this, modes[which]);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
