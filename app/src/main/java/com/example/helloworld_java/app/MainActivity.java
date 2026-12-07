package com.example.helloworld_java.app;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.util.Log;
import java.security.MessageDigest;
import java.math.BigInteger;

import com.example.helloworld_java.auth.LoginActivity;
import com.example.helloworld_java.feature.efficiency.EfficiencyFragment;
import com.example.helloworld_java.reminder.NotificationHelper;
import com.example.helloworld_java.feature.profile.ProfileFragment;
import com.example.helloworld_java.R;
import com.example.helloworld_java.feature.focus.FocusFragment;
import com.example.helloworld_java.feature.home.HomeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
        @Override
        protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        // 调用打印SHA1的方法
            printDebugSHA1();
        NotificationHelper.createNotificationChannel(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
            }
        }
        if (!isUserLoggedIn()) {
            redirectToLogin();
            return;
        }
        setupBottomNavigation();
        if (savedInstanceState == null) {
            showHomeFragment();
        }
    }
    private void printDebugSHA1() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(
                    getPackageName(),
                    PackageManager.GET_SIGNATURES
            );
            for (Signature signature : info.signatures) {
                MessageDigest md = MessageDigest.getInstance("SHA");
                md.update(signature.toByteArray());
                // 转成16进制字符串
                String sha1 = new BigInteger(1, md.digest()).toString(16).toUpperCase();
                // 格式化成百度地图需要的 XX:XX:XX... 形式
                StringBuilder formattedSHA1 = new StringBuilder();
                for (int i = 0; i < sha1.length(); i += 2) {
                    if (i != 0) {
                        formattedSHA1.append(":");
                    }
                    formattedSHA1.append(sha1.substring(i, i + 2));
                }
                // 打印到Logcat
                Log.i("BAIDU_MAP", "✅ 开发版SHA1: " + formattedSHA1);
            }
        } catch (Exception e) {
            Log.e("BAIDU_MAP", "❌ 获取SHA1失败", e);
        }
    }
    private boolean isUserLoggedIn() {
        SharedPreferences autoLoginSp = getSharedPreferences("auto_login", MODE_PRIVATE);
        return autoLoginSp.getBoolean("is_auto_login", false);
    }

    private void redirectToLogin() {
        Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(this::handleNavigation);
    }

    private boolean handleNavigation(MenuItem item) {
        int itemId = item.getItemId();

        if (itemId == R.id.nav_home) {
            showHomeFragment();
            return true;
        } else if (itemId == R.id.nav_focus) {
            showFocusFragment();
            return true;
        } else if (itemId == R.id.nav_efficiency) {
            showEfficiencyFragment();
            return true;
        } else if (itemId == R.id.nav_profile) {
            showProfileFragment();
            return true;
        }
        return false;
    }

    private void showHomeFragment() {
        replaceFragment(new HomeFragment());
        setTitle("我的待办");
    }

    private void showFocusFragment() {
        replaceFragment(new FocusFragment());
        setTitle("专注模式");
    }

    private void showEfficiencyFragment() {
        replaceFragment(new EfficiencyFragment());
        setTitle("效率统计");
    }

    private void showProfileFragment() {
        replaceFragment(new ProfileFragment());
        setTitle("个人中心");
    }

    private void replaceFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

}