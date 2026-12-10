package com.example.helloworld_java.ui.text;

import android.content.Context;

import androidx.annotation.StringRes;

/**
 * “待翻译的文案”：只保存字符串资源 ID 和参数，不保存 Context。
 *
 * <p><b>为什么需要它</b>：ViewModel 负责产生提示（“保存失败”“账号不存在”），
 * 但它不该持有 Context（持有就意味着内存泄漏风险，也没法在 JVM 单元测试里跑）。
 * 可是提示最终要变成一句用户看得懂的话，而这句话必须按当前语言去取。</p>
 *
 * <p>做法：ViewModel 只说“我要显示 {@code R.string.message_save_failed} 这条文案，
 * 参数是 x”，把 {@link UiText} 交给界面；界面拿到资源 ID 后，
 * 用自己的 Context 去 {@code getString} —— 取到的就是当前语言版本。</p>
 *
 * <p>这就是 MVVM 里常见的 “UiText /  Resources 包装” 方案：
 * 业务层不碰 Context，显示层负责翻译。</p>
 */
public final class UiText {

    @StringRes
    private final int resId;
    private final Object[] args;

    private UiText(@StringRes int resId, Object[] args) {
        this.resId = resId;
        this.args = args;
    }

    public static UiText of(@StringRes int resId, Object... args) {
        return new UiText(resId, args);
    }

    @StringRes
    public int getResId() {
        return resId;
    }

    /** 由界面层调用：按当前语言解析成真正的文字 */
    public String resolve(Context context) {
        return context.getString(resId, args);
    }
}
