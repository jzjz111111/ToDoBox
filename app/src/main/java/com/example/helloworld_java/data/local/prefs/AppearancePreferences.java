package com.example.helloworld_java.data.local.prefs;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 外观设置（主题色 + 明暗模式）的唯一存储入口。
 *
 * <p>和历史包袱不同，这里键名只有一处，读写都走方法，避免“某个界面写错键名 → 读不到 → 默认值”。</p>
 */
public class AppearancePreferences {

    private static final String FILE_APPEARANCE = "appearance";
    private static final String KEY_ACCENT = "accent";
    private static final String KEY_NIGHT_MODE = "night_mode";

    private final SharedPreferences prefs;

    public AppearancePreferences(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(FILE_APPEARANCE, Context.MODE_PRIVATE);
    }

    /** 主题色下标，默认 0（青绿） */
    public int getAccent() {
        return prefs.getInt(KEY_ACCENT, 0);
    }

    public void setAccent(int accent) {
        prefs.edit().putInt(KEY_ACCENT, accent).apply();
    }

    /** 明暗模式，默认 0（跟随系统） */
    public int getNightMode() {
        return prefs.getInt(KEY_NIGHT_MODE, 0);
    }

    public void setNightMode(int mode) {
        prefs.edit().putInt(KEY_NIGHT_MODE, mode).apply();
    }
}
