package com.example.helloworld_java.ui.theme;

import android.app.Activity;
import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.helloworld_java.R;
import com.example.helloworld_java.data.local.prefs.AppearancePreferences;

/**
 * 主题（颜色 + 明暗）的统一入口。
 *
 * <p>它只做三件事：</p>
 * <ol>
 *   <li>告诉 Activity “该用哪一份主题”（{@link #applyTheme(Activity)}）；</li>
 *   <li>把明暗模式交给 AppCompat（{@link #applyNightMode(Context)}）；</li>
 *   <li>把用户的选择存起来（{@link #setAccent} / {@link #setNightMode}）。</li>
 * </ol>
 *
 * <p><b>为什么换主题色要重建界面</b>：{@code colorPrimary} 这类主题属性在
 * {@code setTheme()} 时就绑定到当前 Activity 了，运行中改不了。
 * 所以改变选择后只能重建 Activity（本项目的做法是重新拉起 MainActivity），
 * 让它用新的 style 重新走一遍 {@code onCreate}。明暗模式则例外 ——
 * {@code AppCompatDelegate.setDefaultNightMode} 会自己重建所有界面。</p>
 */
public final class ThemeManager {

    /** 主题色：必须与 values/themes.xml 里的四个 style 一一对应 */
    public static final int ACCENT_TEAL = 0;
    public static final int ACCENT_BLUE = 1;
    public static final int ACCENT_PURPLE = 2;
    public static final int ACCENT_ORANGE = 3;

    /** 明暗模式 */
    public static final int NIGHT_FOLLOW_SYSTEM = 0;
    public static final int NIGHT_LIGHT = 1;
    public static final int NIGHT_DARK = 2;

    private ThemeManager() {
    }

    /** 每个 Activity 在 super.onCreate() 之后、setContentView() 之前调用 */
    public static void applyTheme(Activity activity) {
        activity.setTheme(resolveThemeRes(activity));
    }

    private static int resolveThemeRes(Context context) {
        switch (new AppearancePreferences(context).getAccent()) {
            case ACCENT_BLUE:
                return R.style.Theme_HelloWorldJava_Blue;
            case ACCENT_PURPLE:
                return R.style.Theme_HelloWorldJava_Purple;
            case ACCENT_ORANGE:
                return R.style.Theme_HelloWorldJava_Orange;
            case ACCENT_TEAL:
            default:
                return R.style.Theme_HelloWorldJava;
        }
    }

    /**
     * 应用明暗模式。
     *
     * <p>AppCompatDelegate 会：更新 uiMode 配置 → 自动重建所有已启动的 Activity。
     * 所以调用后不需要手动 recreate。</p>
     */
    public static void applyNightMode(Context context) {
        int mode = new AppearancePreferences(context).getNightMode();
        int appCompatMode;
        switch (mode) {
            case NIGHT_LIGHT:
                appCompatMode = AppCompatDelegate.MODE_NIGHT_NO;
                break;
            case NIGHT_DARK:
                appCompatMode = AppCompatDelegate.MODE_NIGHT_YES;
                break;
            case NIGHT_FOLLOW_SYSTEM:
            default:
                appCompatMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
                break;
        }
        AppCompatDelegate.setDefaultNightMode(appCompatMode);
    }

    public static int getAccent(Context context) {
        return new AppearancePreferences(context).getAccent();
    }

    public static void setAccent(Context context, int accent) {
        new AppearancePreferences(context).setAccent(accent);
    }

    public static int getNightMode(Context context) {
        return new AppearancePreferences(context).getNightMode();
    }

    public static void setNightMode(Context context, int mode) {
        new AppearancePreferences(context).setNightMode(mode);
        applyNightMode(context);
    }
}
