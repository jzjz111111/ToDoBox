package com.example.helloworld_java.feature.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.common.UiText;
import com.example.helloworld_java.R;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 修改密码页：校验原密码、新密码规则、两次是否一致，全部由仓库负责。
 */
public class ChangePasswordViewModel extends ViewModel {

    private final UserRepository repository;

    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> changed = new MutableLiveData<>();

    public ChangePasswordViewModel(UserRepository repository) {
        this.repository = repository;
    }

    public LiveData<Event<UiText>> getMessage() {
        return message;
    }

    public LiveData<Event<Boolean>> getChanged() {
        return changed;
    }

    public void changePassword(String oldPassword, String newPassword, String confirmPassword) {
        if (oldPassword == null || oldPassword.isEmpty()) {
            message.setValue(new Event<>(UiText.of(R.string.message_input_old_password)));
            return;
        }
        UserRepository.ChangePasswordResult result =
                repository.changePassword(oldPassword, newPassword, confirmPassword);
        switch (result) {
            case SUCCESS:
                changed.setValue(new Event<>(true));
                break;
            case NOT_LOGGED_IN:
                message.setValue(new Event<>(UiText.of(R.string.message_not_logged_in)));
                break;
            case WRONG_OLD_PASSWORD:
                message.setValue(new Event<>(UiText.of(R.string.message_wrong_old_password)));
                break;
            case INVALID_NEW_PASSWORD:
                message.setValue(new Event<>(UiText.of(R.string.message_new_password_rule)));
                break;
            case PASSWORD_MISMATCH:
                message.setValue(new Event<>(UiText.of(R.string.message_confirm_mismatch)));
                break;
            default:
                break;
        }
    }
}
