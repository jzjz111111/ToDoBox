package com.example.helloworld_java.feature.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.core.Event;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.R;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 登录页的状态与业务：校验输入、比对账号密码、记住密码、发登录结果。
 *
 * <p>Activity 里不再出现 {@code SharedPreferences}、不再出现“密码对不对”的判断，
 * 只负责把输入框内容交给这里，再把这里发出的 Toast / 跳转事件做出来。</p>
 */
public class LoginViewModel extends ViewModel {

    private final UserRepository repository;

    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> loginSuccess = new MutableLiveData<>();

    public LoginViewModel(UserRepository repository) {
        this.repository = repository;
    }

    public LiveData<Event<UiText>> getMessage() {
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
            message.setValue(new Event<>(UiText.of(R.string.message_account_empty)));
            return;
        }

        UserRepository.LoginResult result = repository.login(account, password);
        switch (result) {
            case SUCCESS:
                repository.saveRememberedPassword(account, password, rememberPassword);
                loginSuccess.setValue(new Event<>(true));
                break;
            case ACCOUNT_NOT_FOUND:
                message.setValue(new Event<>(UiText.of(R.string.message_account_not_found)));
                break;
            case WRONG_PASSWORD:
                message.setValue(new Event<>(UiText.of(R.string.message_wrong_password)));
                break;
            default:
                break;
        }
    }
}
