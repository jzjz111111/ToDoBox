package com.example.helloworld_java.app;

import com.example.helloworld_java.databinding.ActivitySplashBinding;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;

import com.example.helloworld_java.ui.theme.ThemeManager;
import android.os.Handler;

import androidx.appcompat.app.AppCompatActivity;

import com.example.helloworld_java.R;
import com.example.helloworld_java.app.MainActivity;
import com.example.helloworld_java.data.repository.UserRepository;
import com.example.helloworld_java.feature.auth.LoginActivity;

/**
 * 启动页：等 2 秒，然后按“是否自动登录”跳转到主界面或登录页。
 *
 * <p>判断逻辑改从 {@link UserRepository} 取，本类不再出现 SharedPreferences 键名。</p>
 */
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {
    private ActivitySplashBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        checkAutoLoginStatus();
    }

    private void checkAutoLoginStatus() {
        boolean isAutoLogin = UserRepository.getInstance(this).isAutoLogin();
        new Handler().postDelayed(() -> {
            Intent intent;
            if (isAutoLogin) {
                intent = new Intent(SplashActivity.this, MainActivity.class);
            } else {
                intent = new Intent(SplashActivity.this, LoginActivity.class);
            }
            startActivity(intent);
            finish();
        }, 2000);
    }
}
