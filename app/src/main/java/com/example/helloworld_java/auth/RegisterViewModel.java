package com.example.helloworld_java.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 注册页的状态与业务：账号/密码规则、两次密码是否一致、账号是否已被占用。
 *
 * <p>这些规则以前写在 Activity 的两个正则里，注册页写一遍、登录页再写一遍，
 * 改规则要改多处。现在只有 {@link UserRepository} 一处。</p>
 */
public class RegisterViewModel extends AndroidViewModel {

    private final UserRepository repository;

    private final MutableLiveData<Event<String>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> registerSuccess = new MutableLiveData<>();

    public RegisterViewModel(@NonNull Application application) {
        super(application);
        repository = UserRepository.getInstance(application);
    }

    public LiveData<Event<String>> getMessage() {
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
                message.setValue(new Event<>("请输入6-12位账号（字母/数字）"));
                break;
            case INVALID_PASSWORD:
                message.setValue(new Event<>("请输入8-16位密码（含字母和数字）"));
                break;
            case PASSWORD_MISMATCH:
                message.setValue(new Event<>("两次输入的密码不一致"));
                break;
            case ACCOUNT_EXISTS:
                message.setValue(new Event<>("该用户名已被注册"));
                break;
            default:
                break;
        }
    }
}
