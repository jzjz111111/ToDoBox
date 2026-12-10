package com.example.helloworld_java.app;

import com.example.helloworld_java.databinding.ActivityMainBinding;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import com.example.helloworld_java.ui.theme.ThemeManager;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.helloworld_java.feature.auth.LoginActivity;
import com.example.helloworld_java.data.repository.UserRepository;
import com.example.helloworld_java.feature.stats.StatsFragment;
import com.example.helloworld_java.feature.profile.ProfileFragment;
import com.example.helloworld_java.R;
import com.example.helloworld_java.feature.focus.FocusFragment;
import com.example.helloworld_java.feature.home.HomeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * 主容器：底部导航 + 四个功能页的切换 + 登录态检查 + 通知权限申请。
 *
 * <p>页面切换用 {@code add + hide/show}，而不是每次 {@code replace(new XxxFragment())}：
 * 前者只创建一次、之后只切换可见性，页面的 View 状态（滚动位置、输入框内容）保留；
 * 后者每次切换都销毁旧页、重建新页，状态全丢，还要重新走一遍 onCreateView。</p>
 *
 * <p>调试用签名 SHA1 的打印已移除（它曾出现在每个用户的启动路径里）。
 * 需要看 SHA1 时用命令行：
 * {@code keytool -list -v -keystore %USERPROFILE%\.android\debug.keystore -alias androiddebugkey -storepass android}</p>
 */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    private static final String TAG_HOME = "tab_home";
    private static final String TAG_FOCUS = "tab_focus";
    private static final String TAG_EFFICIENCY = "tab_stats";
    private static final String TAG_PROFILE = "tab_profile";

    /** 四个 Tab 的 tag，用于“隐藏其它页”时遍历 */
    private static final String[] ALL_TABS = {TAG_HOME, TAG_FOCUS, TAG_EFFICIENCY, TAG_PROFILE};

    /** 转屏/进程重建后要恢复的当前 Tab */
    private static final String STATE_CURRENT_TAB = "state_current_tab";

    private BottomNavigationView bottomNav;
    /** 当前可见的 Tab；首次启动或重建后可能为 null */
    private String currentTag;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // 通知渠道已在 ToDoBoxApp.onCreate 里创建（应用级初始化，不依赖本界面）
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
        // 重建时恢复到上次停留的 Tab，首次启动进入首页
        String tag = savedInstanceState == null
                ? TAG_HOME
                : savedInstanceState.getString(STATE_CURRENT_TAB, TAG_HOME);
        showTab(tag);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CURRENT_TAB, currentTag);
    }

    private boolean isUserLoggedIn() {
        return UserRepository.getInstance(this).isAutoLogin();
    }

    private void redirectToLogin() {
        Toast.makeText(this, R.string.please_login_first, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

    private void setupBottomNavigation() {
        bottomNav = binding.bottomNavigation;
        bottomNav.setOnItemSelectedListener(this::handleNavigation);
    }

    private boolean handleNavigation(MenuItem item) {
        int itemId = item.getItemId();

        if (itemId == R.id.nav_home) {
            showTab(TAG_HOME);
            return true;
        } else if (itemId == R.id.nav_focus) {
            showTab(TAG_FOCUS);
            return true;
        } else if (itemId == R.id.nav_efficiency) {
            showTab(TAG_EFFICIENCY);
            return true;
        } else if (itemId == R.id.nav_profile) {
            showTab(TAG_PROFILE);
            return true;
        }
        return false;
    }

    /**
     * 切换到指定 Tab：已存在的页直接 show，不存在才创建；其余页 hide。
     *
     * <p>{@code add/hide/show} 都在同一个事务里提交，提交是原子的，
     * 不会出现“两个页同时可见”的中间状态。</p>
     */
    private void showTab(String tag) {
        if (tag.equals(currentTag)) {
            return;
        }
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        tx.setReorderingAllowed(true);

        Fragment target = fm.findFragmentByTag(tag);
        if (target == null) {
            // 第一次进这个 Tab：创建并加入容器
            tx.add(R.id.fragment_container, createFragment(tag), tag);
        } else {
            // 之前进过：它还在，只是被 hide 了，重新显示即可（状态都还在）
            tx.show(target);
        }

        for (String other : ALL_TABS) {
            if (other.equals(tag)) {
                continue;
            }
            Fragment fragment = fm.findFragmentByTag(other);
            if (fragment != null) {
                tx.hide(fragment);
            }
        }
        tx.commit();

        currentTag = tag;
        // setChecked 只改选中态，不会回调 OnItemSelectedListener，避免递归切换
        bottomNav.getMenu().findItem(menuIdOf(tag)).setChecked(true);
        setTitle(titleOf(tag));
    }

    /** Tab tag → 对应的 Fragment 实例（只在第一次进入该 Tab 时调用） */
    private Fragment createFragment(String tag) {
        switch (tag) {
            case TAG_FOCUS:
                return new FocusFragment();
            case TAG_EFFICIENCY:
                return new StatsFragment();
            case TAG_PROFILE:
                return new ProfileFragment();
            case TAG_HOME:
            default:
                return new HomeFragment();
        }
    }

    private int menuIdOf(String tag) {
        switch (tag) {
            case TAG_FOCUS:
                return R.id.nav_focus;
            case TAG_EFFICIENCY:
                return R.id.nav_efficiency;
            case TAG_PROFILE:
                return R.id.nav_profile;
            case TAG_HOME:
            default:
                return R.id.nav_home;
        }
    }

    private String titleOf(String tag) {
        switch (tag) {
            case TAG_FOCUS:
                return getString(R.string.focus_pattern);
            case TAG_EFFICIENCY:
                return getString(R.string.efficiency_statistics);
            case TAG_PROFILE:
                return getString(R.string.profile_center);
            case TAG_HOME:
            default:
                return getString(R.string.my_todo);
        }
    }
}
