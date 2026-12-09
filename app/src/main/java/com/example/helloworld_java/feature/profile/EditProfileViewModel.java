package com.example.helloworld_java.feature.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.data.model.UserProfile;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 编辑资料页：初始值从仓库读，保存时由仓库判断“账号格式 / 邮箱格式 / 是否被占用”。
 */
public class EditProfileViewModel extends AndroidViewModel {

    private final UserRepository repository;

    private final MutableLiveData<UserProfile> initial = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> saved = new MutableLiveData<>();

    public EditProfileViewModel(@NonNull Application application) {
        super(application);
        repository = UserRepository.getInstance(application);
        initial.setValue(repository.loadProfile());
    }

    public LiveData<UserProfile> getInitial() {
        return initial;
    }

    public LiveData<Event<String>> getMessage() {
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
                message.setValue(new Event<>("登录状态已失效，请重新登录"));
                break;
            case INVALID_ACCOUNT:
                message.setValue(new Event<>("请输入6-12位账号（字母/数字）"));
                break;
            case INVALID_EMAIL:
                message.setValue(new Event<>("请输入有效的邮箱"));
                break;
            case USERNAME_TAKEN:
                message.setValue(new Event<>("该用户名已被注册，请更换"));
                break;
            default:
                break;
        }
    }
}
