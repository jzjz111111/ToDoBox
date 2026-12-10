package com.example.helloworld_java.feature.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.core.Event;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.R;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 注册页的状态与业务：账号/密码规则、两次密码是否一致、账号是否已被占用。
 *
 * <p>这些规则以前写在 Activity 的两个正则里，注册页写一遍、登录页再写一遍，
 * 改规则要改多处。现在只有 {@link UserRepository} 一处。</p>
 */
public class RegisterViewModel extends ViewModel {

    private final UserRepository repository;

    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> registerSuccess = new MutableLiveData<>();

    public RegisterViewModel(UserRepository repository) {
        this.repository = repository;
    }

    public LiveData<Event<UiText>> getMessage() {
        return message;
    }

    public LiveData<Event<Boolean>> getRegisterSuccess() {
        return registerSuccess;
    }

    public void register(String account, String password, String confirmPassword) {
        UserRepository.RegisterResult result = repository.register(account, password, confirmPassword);
        switch (result) {
            case SUCCESS:
                registerSuccess.setValue(new Event<>(true));
                break;
            case INVALID_ACCOUNT:
                message.setValue(new Event<>(UiText.of(R.string.message_invalid_account)));
                break;
            case INVALID_PASSWORD:
                message.setValue(new Event<>(UiText.of(R.string.message_invalid_password)));
                break;
            case PASSWORD_MISMATCH:
                message.setValue(new Event<>(UiText.of(R.string.message_password_mismatch)));
                break;
            case ACCOUNT_EXISTS:
                message.setValue(new Event<>(UiText.of(R.string.message_account_exists)));
                break;
            default:
                break;
        }
    }
}
