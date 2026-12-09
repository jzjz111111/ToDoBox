package com.example.helloworld_java.data.local.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.helloworld_java.data.local.security.SecretStore;

/**
 * 账号相关存储的**唯一入口**：所有键名、文件名都只在这里出现一次。
 *
 * <p>改造前，{@code "user_info"}、{@code "auto_login"}、{@code "current_user"} 这些字符串
 * 散落在 7 个 Activity/Fragment 里。键名写错不会报错，只会“读不到”，
 * 排查起来极其费劲。</p>
 *
 * <p>本类只负责“存取”，不做业务判断（比如“账号有没有注册过”“密码对不对”），
 * 那些在 {@code UserRepository} 里。</p>
 */
public class UserPreferences {

    private static final String FILE_USER_INFO = "user_info";
    private static final String FILE_AUTO_LOGIN = "auto_login";
    private static final String FILE_LOGIN_MEMORY = "user_login_info";

    private static final String KEY_CURRENT_USER = "current_user";
    private static final String KEY_CURRENT_EMAIL = "current_email";
    private static final String KEY_CURRENT_AVATAR = "current_avatar";

    private static final String KEY_AUTO_LOGIN = "is_auto_login";

    private static final String KEY_REMEMBER = "remember_pwd";
    private static final String KEY_REMEMBER_ACCOUNT = "account";
    private static final String KEY_REMEMBER_PASSWORD = "password";

    private final SharedPreferences userInfo;
    private final SharedPreferences autoLogin;
    private final SharedPreferences loginMemory;
    /** 加解密需要 Context（Keystore 是系统服务） */
    private final Context appContext;

    public UserPreferences(Context context) {
        Context app = context.getApplicationContext();
        appContext = app;
        userInfo = app.getSharedPreferences(FILE_USER_INFO, Context.MODE_PRIVATE);
        autoLogin = app.getSharedPreferences(FILE_AUTO_LOGIN, Context.MODE_PRIVATE);
        loginMemory = app.getSharedPreferences(FILE_LOGIN_MEMORY, Context.MODE_PRIVATE);
    }

    /* ---------------- 账号表（账号 → 密码摘要） ---------------- */

    public boolean hasAccount(String account) {
        return account != null && userInfo.contains(account);
    }

    /** 返回已存的密码摘要；不存在返回 null */
    public String getStoredPassword(String account) {
        return userInfo.getString(account, null);
    }

    public void putAccount(String account, String storedPassword) {
        userInfo.edit().putString(account, storedPassword).apply();
    }

    public void removeAccount(String account) {
        userInfo.edit().remove(account).apply();
    }

    /* ---------------- 当前登录用户 ---------------- */

    public String getCurrentUser() {
        return userInfo.getString(KEY_CURRENT_USER, "");
    }

    public void setCurrentUser(String user) {
        userInfo.edit().putString(KEY_CURRENT_USER, user).apply();
    }

    public String getCurrentEmail() {
        String user = getCurrentUser();
        return userInfo.getString(KEY_CURRENT_EMAIL, user + "@example.com");
    }

    public void setCurrentEmail(String email) {
        userInfo.edit().putString(KEY_CURRENT_EMAIL, email).apply();
    }

    public String getAvatarPath() {
        return userInfo.getString(KEY_CURRENT_AVATAR, null);
    }

    public void setAvatarPath(String path) {
        userInfo.edit().putString(KEY_CURRENT_AVATAR, path).apply();
    }

    /* ---------------- 自动登录 ---------------- */

    public boolean isAutoLogin() {
        return autoLogin.getBoolean(KEY_AUTO_LOGIN, false);
    }

    public void setAutoLogin(boolean enabled) {
        autoLogin.edit().putBoolean(KEY_AUTO_LOGIN, enabled).apply();
    }

    public void clearAutoLogin() {
        autoLogin.edit().clear().apply();
    }

    /* ---------------- 记住密码（登录页填充用） ---------------- */

    public boolean isRememberPassword() {
        return loginMemory.getBoolean(KEY_REMEMBER, false);
    }

    public String getRememberedAccount() {
        return loginMemory.getString(KEY_REMEMBER_ACCOUNT, "");
    }

    /**
     * 取回记住的密码（需要能还原成明文填进输入框，所以是“可逆加密”而不是哈希）。
     *
     * <p>兼容历史数据：老版本直接存明文，读到没有 {@code enc:} 前缀的值时，
     * 原样返回并顺手升级成密文，老用户无感知。</p>
     */
    public String getRememberedPassword() {
        String raw = loginMemory.getString(KEY_REMEMBER_PASSWORD, "");
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        // 历史明文：迁移成密文后再返回
        if (!raw.startsWith(SecretStore.CIPHER_PREFIX)) {
            String encrypted = SecretStore.encrypt(appContext, raw);
            if (encrypted != null) {
                loginMemory.edit().putString(KEY_REMEMBER_PASSWORD, encrypted).apply();
            }
            return raw;
        }
        String plain = SecretStore.decrypt(appContext, raw);
        // 密钥失效（换机、清数据）时解不出来：返回空串，让用户重新输入
        return plain == null ? "" : plain;
    }

    public void saveRemembered(String account, String password) {
        String stored = SecretStore.encrypt(appContext, password);
        SharedPreferences.Editor editor = loginMemory.edit()
                .putString(KEY_REMEMBER_ACCOUNT, account)
                .putBoolean(KEY_REMEMBER, true);
        if (stored != null) {
            editor.putString(KEY_REMEMBER_PASSWORD, stored);
        } else {
            // 加密不可用（极少数机型/Keystore 异常）：宁可不记住密码，也不落明文
            editor.remove(KEY_REMEMBER_PASSWORD);
        }
        editor.apply();
    }

    public void clearRemembered() {
        loginMemory.edit().clear().apply();
    }
}
