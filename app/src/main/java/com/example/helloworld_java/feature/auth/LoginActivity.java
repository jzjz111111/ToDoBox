package com.example.helloworld_java.feature.auth;

import com.example.helloworld_java.databinding.ActivityLoginBinding;
import android.content.Intent;
import android.os.Bundle;

import com.example.helloworld_java.ui.theme.ThemeManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.app.MainActivity;
import com.example.helloworld_java.di.ViewModelFactory;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 登录界面：只负责“显示”和“转发”。
 *
 * <p>改造前它自己做三件事：校验输入、读 SharedPreferences 比对密码、写“记住密码”。
 * 现在这些都在 {@link LoginViewModel} + {@code UserRepository} 里，
 * 本类没有一行 SharedPreferences。</p>
 */
public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;

    private EditText etAccount;
    private EditText etPwd;
    private CheckBox cbRememberPwd;
    private Button btnLogin;
    private Button btnRegister;

    private LoginViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        EdgeToEdge.enable(this);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        adaptSystemBars();
        initViews();
        initViewModel();
        bindButtonClick();
    }

    private void adaptSystemBars() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void initViews() {
        etAccount = binding.etAccount;
        etPwd = binding.etPwd;
        cbRememberPwd = binding.cbRememberPwd;
        btnLogin = binding.btnLogin;
        btnRegister = binding.btnRegister;
    }

    private void initViewModel() {
        // 依赖由界面层决定（组合根）：ViewModel 不再自己去 getInstance
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new LoginViewModel(UserRepository.getInstance(this))))
                .get(LoginViewModel.class);

        // 回填上次“记住密码”的账号
        if (viewModel.isRememberPassword()) {
            etAccount.setText(viewModel.getRememberedAccount());
            etPwd.setText(viewModel.getRememberedPassword());
            cbRememberPwd.setChecked(true);
        }

        viewModel.getMessage().observe(this, event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null) {
                Toast.makeText(this, text.resolve(this), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getLoginSuccess().observe(this, event -> {
            Boolean success = event == null ? null : event.getContentIfNotHandled();
            if (success == null || !success) {
                return;
            }
            Toast.makeText(this, R.string.login_success, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    private void bindButtonClick() {
        btnLogin.setOnClickListener(v -> viewModel.login(
                etAccount.getText().toString().trim(),
                etPwd.getText().toString().trim(),
                cbRememberPwd.isChecked()));

        btnRegister.setOnClickListener(v -> {
            Toast.makeText(this, R.string.jumping_to_register, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, RegisterActivity.class));
        });
    }
}
