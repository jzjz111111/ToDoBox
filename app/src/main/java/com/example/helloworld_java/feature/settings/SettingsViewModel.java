package com.example.helloworld_java.feature.settings;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.helloworld_java.data.local.prefs.AppearancePreferences;
import com.example.helloworld_java.ui.theme.ThemeManager;

/**
 * 设置页的状态与写入。
 *
 * <p>它只管三件事：读当前选择、写新选择、把结果通过 {@link LiveData} 告诉界面。
 * “换主题色要重启界面”“换语言由 AppCompat 重建”这些副作用留在 Activity，
 * 因为那是界面生命周期层面的动作，不是状态。</p>
 */
public class SettingsViewModel extends AndroidViewModel {

    public static final int LANG_FOLLOW_SYSTEM = 0;
    public static final int LANG_CHINESE = 1;
    public static final int LANG_ENGLISH = 2;

    /** 一次设置页需要的全部状态 */
    public static final class State {
        public final int accent;
        public final int nightMode;
        public final int language;

        State(int accent, int nightMode, int language) {
            this.accent = accent;
            this.nightMode = nightMode;
            this.language = language;
        }
    }

    private final AppearancePreferences preferences;
    private final MutableLiveData<State> state = new MutableLiveData<>();

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        preferences = new AppearancePreferences(application);
    }

    public LiveData<State> getState() {
        return state;
    }

    /** 每次回到前台调用：用户可能刚从系统设置页返回 */
    public void refresh() {
        state.setValue(new State(
                preferences.getAccent(),
                preferences.getNightMode(),
                currentLanguage()));
    }

    public void setAccent(int accent) {
        if (accent == preferences.getAccent()) {
            return;
        }
        preferences.setAccent(accent);
        refresh();
    }

    /** 明暗模式交给 AppCompat：它会自动重建所有界面，不需要手动 recreate */
    public void setNightMode(int mode) {
        ThemeManager.setNightMode(getApplication(), mode);
        refresh();
    }

    public void setLanguage(int language) {
        switch (language) {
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
        refresh();
    }

    private int currentLanguage() {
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
}
