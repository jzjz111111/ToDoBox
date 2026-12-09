package com.example.helloworld_java.data.repository;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.helloworld_java.data.local.prefs.UserPreferences;
import com.example.helloworld_java.data.local.security.PasswordHasher;
import com.example.helloworld_java.data.model.UserProfile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 账号与个人资料的**唯一业务入口**。
 *
 * <p>它负责三件事，界面一律不碰：</p>
 * <ol>
 *   <li>业务规则：账号格式、密码格式、两次密码是否一致、账号是否已注册；</li>
 *   <li>安全：密码只存摘要（见 {@link PasswordHasher}）；</li>
 *   <li>线程：头像文件读写放到单线程池，回调切回主线程。</li>
 * </ol>
 *
 * <p>界面拿到的只有结果枚举（{@code LoginResult} 等），不需要知道数据存在哪、
 * 是 SharedPreferences 还是后端接口。</p>
 */
public class UserRepository {

    private static final String TAG = "UserRepository";

    private static final String ACCOUNT_REGEX = "^[A-Za-z0-9]{6,12}$";
    private static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{8,16}$";

    private static volatile UserRepository INSTANCE;

    private final Context appContext;
    private final UserPreferences preferences;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnDone<T> {
        void onDone(T result);
    }

    public enum LoginResult {
        SUCCESS,
        ACCOUNT_NOT_FOUND,
        WRONG_PASSWORD
    }

    public enum RegisterResult {
        SUCCESS,
        INVALID_ACCOUNT,
        INVALID_PASSWORD,
        PASSWORD_MISMATCH,
        ACCOUNT_EXISTS
    }

    public enum ChangePasswordResult {
        SUCCESS,
        NOT_LOGGED_IN,
        WRONG_OLD_PASSWORD,
        INVALID_NEW_PASSWORD,
        PASSWORD_MISMATCH
    }

    public enum ProfileResult {
        SUCCESS,
        NOT_LOGGED_IN,
        INVALID_ACCOUNT,
        INVALID_EMAIL,
        USERNAME_TAKEN
    }

    private UserRepository(Context context) {
        appContext = context.getApplicationContext();
        preferences = new UserPreferences(appContext);
    }

    public static UserRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (UserRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new UserRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    /* ================= 登录 / 注册 ================= */

    public LoginResult login(String account, String password) {
        String stored = preferences.getStoredPassword(account);
        if (stored == null) {
            return LoginResult.ACCOUNT_NOT_FOUND;
        }
        if (!PasswordHasher.verify(password, stored)) {
            return LoginResult.WRONG_PASSWORD;
        }
        // 旧版本存的是明文，登录成功后顺手升级成摘要，用户无感
        if (!PasswordHasher.isHashed(stored)) {
            preferences.putAccount(account, PasswordHasher.hash(password));
        }
        preferences.setCurrentUser(account);
        preferences.setAutoLogin(true);
        return LoginResult.SUCCESS;
    }

    public RegisterResult register(String account, String password, String confirmPassword) {
        if (account == null || !account.matches(ACCOUNT_REGEX)) {
            return RegisterResult.INVALID_ACCOUNT;
        }
        if (password == null || !password.matches(PASSWORD_REGEX)) {
            return RegisterResult.INVALID_PASSWORD;
        }
        if (!password.equals(confirmPassword)) {
            return RegisterResult.PASSWORD_MISMATCH;
        }
        if (preferences.hasAccount(account)) {
            return RegisterResult.ACCOUNT_EXISTS;
        }
        preferences.putAccount(account, PasswordHasher.hash(password));
        return RegisterResult.SUCCESS;
    }

    /* ================= 记住密码 ================= */

    public boolean isRememberPassword() {
        return preferences.isRememberPassword();
    }

    public String getRememberedAccount() {
        return preferences.getRememberedAccount();
    }

    public String getRememberedPassword() {
        return preferences.getRememberedPassword();
    }

    public void saveRememberedPassword(String account, String password, boolean remember) {
        if (remember) {
            preferences.saveRemembered(account, password);
        } else {
            preferences.clearRemembered();
        }
    }

    /* ================= 会话 ================= */

    public boolean isAutoLogin() {
        return preferences.isAutoLogin();
    }

    public UserProfile loadProfile() {
        return new UserProfile(
                preferences.getCurrentUser(),
                preferences.getCurrentEmail(),
                preferences.getAvatarPath());
    }

    public void logout() {
        preferences.clearAutoLogin();
    }

    /* ================= 修改密码 ================= */

    public ChangePasswordResult changePassword(String oldPassword, String newPassword, String confirmPassword) {
        String user = preferences.getCurrentUser();
        if (user.isEmpty()) {
            return ChangePasswordResult.NOT_LOGGED_IN;
        }
        String stored = preferences.getStoredPassword(user);
        if (stored == null || !PasswordHasher.verify(oldPassword, stored)) {
            return ChangePasswordResult.WRONG_OLD_PASSWORD;
        }
        if (newPassword == null || !newPassword.matches(PASSWORD_REGEX)) {
            return ChangePasswordResult.INVALID_NEW_PASSWORD;
        }
        if (!newPassword.equals(confirmPassword)) {
            return ChangePasswordResult.PASSWORD_MISMATCH;
        }
        preferences.putAccount(user, PasswordHasher.hash(newPassword));

        // 记住密码里存的就是这个账号时，同步更新，否则下次自动填充的还是旧密码
        if (preferences.isRememberPassword() && user.equals(preferences.getRememberedAccount())) {
            preferences.saveRemembered(user, newPassword);
        }
        return ChangePasswordResult.SUCCESS;
    }

    /* ================= 修改资料 ================= */

    public ProfileResult updateProfile(String newUsername, String email) {
        String oldUsername = preferences.getCurrentUser();
        if (oldUsername.isEmpty()) {
            return ProfileResult.NOT_LOGGED_IN;
        }
        if (newUsername == null || !newUsername.matches(ACCOUNT_REGEX)) {
            return ProfileResult.INVALID_ACCOUNT;
        }
        if (email == null || email.trim().isEmpty() || !email.contains("@")) {
            return ProfileResult.INVALID_EMAIL;
        }
        if (!newUsername.equals(oldUsername)) {
            if (preferences.hasAccount(newUsername)) {
                return ProfileResult.USERNAME_TAKEN;
            }
            // 账号名就是密码摘要那条记录的键，改名等于“搬迁这条记录”
            String storedPassword = preferences.getStoredPassword(oldUsername);
            preferences.putAccount(newUsername, storedPassword == null ? "" : storedPassword);
            preferences.removeAccount(oldUsername);
        }
        preferences.setCurrentUser(newUsername);
        preferences.setCurrentEmail(email.trim());

        if (preferences.isRememberPassword() && oldUsername.equals(preferences.getRememberedAccount())) {
            preferences.saveRemembered(newUsername, preferences.getRememberedPassword());
        }
        return ProfileResult.SUCCESS;
    }

    /* ================= 头像 ================= */

    /**
     * 把选中的图片复制到应用私有目录，并记住路径。
     *
     * <p>为什么不在界面里做：文件读写是耗时操作，放主线程会卡顿；
     * 而且“存到哪、叫什么名字”属于存储细节，界面不该知道。</p>
     */
    public void saveAvatar(Uri uri, OnDone<String> callback) {
        ioExecutor.execute(() -> {
            String savedPath = null;
            File avatarFile = new File(appContext.getFilesDir(), "user_avatar.jpg");
            try (InputStream input = appContext.getContentResolver().openInputStream(uri);
                 OutputStream output = new FileOutputStream(avatarFile)) {
                if (input != null) {
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        output.write(buffer, 0, read);
                    }
                    savedPath = avatarFile.getAbsolutePath();
                    preferences.setAvatarPath(savedPath);
                }
            } catch (Exception e) {
                Log.e(TAG, "保存头像失败", e);
            }
            final String result = savedPath;
            if (callback != null) {
                mainHandler.post(() -> callback.onDone(result));
            }
        });
    }
}
