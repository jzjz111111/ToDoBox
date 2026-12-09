package com.example.helloworld_java.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 登录页的状态与业务：校验输入、比对账号密码、记住密码、发登录结果。
 *
 * <p>Activity 里不再出现 {@code SharedPreferences}、不再出现“密码对不对”的判断，
 * 只负责把输入框内容交给这里，再把这里发出的 Toast / 跳转事件做出来。</p>
 */
public class LoginViewModel extends AndroidViewModel {

    private final UserRepository repository;

    private final MutableLiveData<Event<String>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> loginSuccess = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application application) {
        super(application);
        repository = UserRepository.getInstance(application);
    }

    public LiveData<Event<String>> getMessage() {
        return message;
    }

    public LiveData<Event<Boolean>> getLoginSuccess() {
        return loginSuccess;
    }

    /* ---------------- 记住密码（用于进入页面时回填输入框） ---------------- */

    public boolean isRememberPassword() {
        return repository.isRememberPassword();
    }

    public String getRememberedAccount() {
        return repository.getRememberedAccount();
    }

    public String getRememberedPassword() {
        return repository.getRememberedPassword();
    }

    /* ---------------- 登录 ---------------- */

    public void login(String account, String password, boolean rememberPassword) {
        if (account == null || account.isEmpty() || password == null || password.isEmpty()) {
            message.setValue(new Event<>("账号或密码不能为空"));
            return;
        }

        UserRepository.LoginResult result = repository.login(account, password);
        switch (result) {
            case SUCCESS:
                repository.saveRememberedPassword(account, password, rememberPassword);
                loginSuccess.setValue(new Event<>(true));
                break;
            case ACCOUNT_NOT_FOUND:
                message.setValue(new Event<>("账号不存在，请注册一个吧"));
                break;
            case WRONG_PASSWORD:
                message.setValue(new Event<>("密码错误"));
                break;
            default:
                break;
        }
    }
}
