package com.example.helloworld_java.data.model;

/**
 * 个人资料的数据模型：只装数据，不带任何 Android 依赖，界面和 ViewModel 都能用它。
 */
public class UserProfile {

    private final String username;
    private final String email;
    private final String avatarPath;

    public UserProfile(String username, String email, String avatarPath) {
        this.username = username == null ? "" : username;
        this.email = email == null ? "" : email;
        this.avatarPath = avatarPath;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getAvatarPath() {
        return avatarPath;
    }

    public boolean hasAvatarFile() {
        return avatarPath != null && !avatarPath.isEmpty();
    }
}
