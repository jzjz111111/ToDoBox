package com.example.helloworld_java.feature.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 修改密码页：校验原密码、新密码规则、两次是否一致，全部由仓库负责。
 */
public class ChangePasswordViewModel extends AndroidViewModel {

    private final UserRepository repository;

    private final MutableLiveData<Event<String>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> changed = new MutableLiveData<>();

    public ChangePasswordViewModel(@NonNull Application application) {
        super(application);
        repository = UserRepository.getInstance(application);
    }

    public LiveData<Event<String>> getMessage() {
        return message;
    }

    public LiveData<Event<Boolean>> getChanged() {
        return changed;
    }

    public void changePassword(String oldPassword, String newPassword, String confirmPassword) {
        if (oldPassword == null || oldPassword.isEmpty()) {
            message.setValue(new Event<>("请输入原密码"));
            return;
        }
        UserRepository.ChangePasswordResult result =
                repository.changePassword(oldPassword, newPassword, confirmPassword);
        switch (result) {
            case SUCCESS:
                changed.setValue(new Event<>(true));
                break;
            case NOT_LOGGED_IN:
                message.setValue(new Event<>("登录状态已失效，请重新登录"));
                break;
            case WRONG_OLD_PASSWORD:
                message.setValue(new Event<>("原密码输入错误"));
                break;
            case INVALID_NEW_PASSWORD:
                message.setValue(new Event<>("新密码需为8-16位，且包含字母和数字"));
                break;
            case PASSWORD_MISMATCH:
                message.setValue(new Event<>("两次输入的新密码不一致"));
                break;
            default:
                break;
        }
    }
}
