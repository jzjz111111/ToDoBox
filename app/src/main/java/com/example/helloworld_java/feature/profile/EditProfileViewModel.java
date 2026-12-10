package com.example.helloworld_java.feature.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.common.UiText;
import com.example.helloworld_java.R;
import com.example.helloworld_java.data.model.UserProfile;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 编辑资料页：初始值从仓库读，保存时由仓库判断“账号格式 / 邮箱格式 / 是否被占用”。
 */
public class EditProfileViewModel extends ViewModel {

    private final UserRepository repository;

    private final MutableLiveData<UserProfile> initial = new MutableLiveData<>();
    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> saved = new MutableLiveData<>();

    public EditProfileViewModel(UserRepository repository) {
        this.repository = repository;
        initial.setValue(repository.loadProfile());
    }

    public LiveData<UserProfile> getInitial() {
        return initial;
    }

    public LiveData<Event<UiText>> getMessage() {
        return message;
    }

    public LiveData<Event<Boolean>> getSaved() {
        return saved;
    }

    public void save(String username, String email) {
        UserRepository.ProfileResult result = repository.updateProfile(username, email);
        switch (result) {
            case SUCCESS:
                saved.setValue(new Event<>(true));
                break;
            case NOT_LOGGED_IN:
                message.setValue(new Event<>(UiText.of(R.string.message_not_logged_in)));
                break;
            case INVALID_ACCOUNT:
                message.setValue(new Event<>(UiText.of(R.string.message_invalid_account)));
                break;
            case INVALID_EMAIL:
                message.setValue(new Event<>(UiText.of(R.string.message_invalid_email)));
                break;
            case USERNAME_TAKEN:
                message.setValue(new Event<>(UiText.of(R.string.message_username_taken)));
                break;
            default:
                break;
        }
    }
}
