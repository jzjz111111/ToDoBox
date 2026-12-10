package com.example.helloworld_java.feature.profile;

import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.common.UiText;
import com.example.helloworld_java.R;
import com.example.helloworld_java.data.model.UserProfile;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 个人中心的状态：当前用户资料、头像保存结果、退出登录。
 *
 * <p>头像文件的复制以前写在 Fragment 里，还在主线程跑。现在交给
 * {@link UserRepository#saveAvatar}，Fragment 只把用户选中的 Uri 递进来。</p>
 */
public class ProfileViewModel extends ViewModel {

    private final UserRepository repository;

    private final MutableLiveData<UserProfile> profile = new MutableLiveData<>();
    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> loggedOut = new MutableLiveData<>();

    public ProfileViewModel(UserRepository repository) {
        this.repository = repository;
        refresh();
    }

    public LiveData<UserProfile> getProfile() {
        return profile;
    }

    public LiveData<Event<UiText>> getMessage() {
        return message;
    }

    public LiveData<Event<Boolean>> getLoggedOut() {
        return loggedOut;
    }

    /** 重新读一次资料（编辑资料返回、头像保存完成后调用） */
    public void refresh() {
        profile.setValue(repository.loadProfile());
    }

    public void onAvatarPicked(Uri uri) {
        if (uri == null) {
            return;
        }
        repository.saveAvatar(uri, savedPath -> {
            if (savedPath == null) {
                message.setValue(new Event<>(UiText.of(R.string.message_avatar_save_failed)));
            } else {
                refresh();
            }
        });
    }

    public void logout() {
        repository.logout();
        loggedOut.setValue(new Event<>(true));
    }
}
