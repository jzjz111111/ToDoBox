package com.example.helloworld_java.feature.settings;

import com.example.helloworld_java.databinding.ActivitySettingsBinding;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.data.platform.reminder.ReminderScheduler;
import com.example.helloworld_java.ui.theme.ThemeManager;

/**
 * 应用设置页。
 *
 * <p>本页分两类内容：</p>
 * <ul>
 *   <li><b>系统能力入口</b>：精确提醒权限、通知权限、版本号 —— 状态从系统读，
 *       属于界面与系统之间的交互，留在 Activity；</li>
 *   <li><b>用户偏好</b>：语言、主题色、明暗模式 —— 读写与判断都在
 *       {@link SettingsViewModel}，本类只负责弹对话框和重启界面。</li>
 * </ul>
 */
public class SettingsActivity extends AppCompatActivity {
    private ActivitySettingsBinding binding;

    private TextView tvExactStatus;
    private TextView tvNotificationStatus;
    private TextView tvLanguageValue;
    private TextView tvThemeColorValue;
    private TextView tvNightModeValue;

    private SettingsViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);

        tvExactStatus = binding.tvExactStatus;
        tvNotificationStatus = binding.tvNotificationStatus;
        tvLanguageValue = binding.tvLanguageValue;
        tvThemeColorValue = binding.tvThemeColorValue;
        tvNightModeValue = binding.tvNightModeValue;
        TextView tvVersion = binding.tvVersion;
        tvVersion.setText(getVersionName());

        binding.rowLanguage.setOnClickListener(v -> showLanguageDialog());
        binding.rowThemeColor.setOnClickListener(v -> showThemeColorDialog());
        binding.rowNightMode.setOnClickListener(v -> showNightModeDialog());
        binding.rowExactAlarm.setOnClickListener(v -> openExactAlarmSettings());
        binding.rowNotification.setOnClickListener(v -> openNotificationSettings());
        binding.btnBack.setOnClickListener(v -> finish());

        viewModel.getState().observe(this, this::renderState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 用户可能刚从系统设置页返回，每次回到前台都重新读一次
        refreshStatus();
        viewModel.refresh();
    }

    private void renderState(SettingsViewModel.State state) {
        if (state == null) {
            return;
        }
        tvLanguageValue.setText(languageNameRes(state.language));
        tvThemeColorValue.setText(themeNameRes(state.accent));
        tvNightModeValue.setText(nightModeNameRes(state.nightMode));
    }

    /* ---------------- 系统能力与权限 ---------------- */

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

    /* ---------------- 语言 ---------------- */

    private void showLanguageDialog() {
        CharSequence[] items = {
                getString(R.string.language_follow_system),
                getString(R.string.language_zh),
                getString(R.string.language_en)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.language_dialog_title)
                .setSingleChoiceItems(items, currentState().language, (dialog, which) -> {
                    dialog.dismiss();
                    viewModel.setLanguage(which);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int languageNameRes(int language) {
        switch (language) {
            case SettingsViewModel.LANG_CHINESE:
                return R.string.language_zh;
            case SettingsViewModel.LANG_ENGLISH:
                return R.string.language_en;
            case SettingsViewModel.LANG_FOLLOW_SYSTEM:
            default:
                return R.string.language_follow_system;
        }
    }

    /* ---------------- 主题色 / 明暗模式 ---------------- */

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
        int current = currentState().accent;
        for (int i = 0; i < accents.length; i++) {
            items[i] = getString(themeNameRes(accents[i]));
            if (accents[i] == current) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.theme_color_dialog_title)
                .setSingleChoiceItems(items, checked, (dialog, which) -> {
                    dialog.dismiss();
                    applyAccent(accents[which], current);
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
    private void applyAccent(int accent, int previous) {
        if (accent == previous) {
            return;
        }
        viewModel.setAccent(accent);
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
        int current = currentState().nightMode;
        for (int i = 0; i < modes.length; i++) {
            items[i] = getString(nightModeNameRes(modes[i]));
            if (modes[i] == current) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.night_mode_dialog_title)
                .setSingleChoiceItems(items, checked, (dialog, which) -> {
                    dialog.dismiss();
                    // setDefaultNightMode 会自己重建当前界面，不需要手动 recreate
                    viewModel.setNightMode(modes[which]);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private SettingsViewModel.State currentState() {
        SettingsViewModel.State state = viewModel.getState().getValue();
        if (state == null) {
            viewModel.refresh();
            state = viewModel.getState().getValue();
        }
        return state;
    }
}
