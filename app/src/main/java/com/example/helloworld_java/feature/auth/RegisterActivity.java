package com.example.helloworld_java.feature.auth;

import com.example.helloworld_java.databinding.ActivityRegisterBinding;
import android.os.Bundle;

import com.example.helloworld_java.ui.theme.ThemeManager;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.di.ViewModelFactory;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.data.repository.UserRepository;

/**
 * 注册界面：只收集输入、显示提示。
 *
 * <p>账号/密码的正则规则、两次密码比对、账号是否已注册，全部在
 * {@link RegisterViewModel} 与 {@code UserRepository} 里，界面不再持有正则。</p>
 */
public class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding binding;

    private EditText etRegisterAccount;
    private EditText etRegisterPwd;
    private EditText etRegisterConfirmPwd;
    private Button btnRegister;
    private Button btnBackLogin;

    private RegisterViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        initViews();
        setEditTextProperties();
        initViewModel();
        bindButtonClick();
    }

    private void initViews() {
        etRegisterAccount = binding.etRegisterAccount;
        etRegisterPwd = binding.etRegisterPwd;
        etRegisterConfirmPwd = binding.etRegisterConfirmPwd;
        btnRegister = binding.btnRegisterSubmit;
        btnBackLogin = binding.btnBackLogin;
    }

    private void setEditTextProperties() {
        etRegisterAccount.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        etRegisterAccount.setHint("6-12位账号（字母/数字）");

        etRegisterPwd.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etRegisterPwd.setHint(R.string.register_pwd_rule_hint);

        etRegisterConfirmPwd.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etRegisterConfirmPwd.setHint(R.string.register_confirm_hint);
    }

    private void initViewModel() {
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new RegisterViewModel(UserRepository.getInstance(this))))
                .get(RegisterViewModel.class);

        viewModel.getMessage().observe(this, event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null) {
                Toast.makeText(getApplicationContext(), text.resolve(this), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getRegisterSuccess().observe(this, event -> {
            Boolean success = event == null ? null : event.getContentIfNotHandled();
            if (success == null || !success) {
                return;
            }
            Toast.makeText(getApplicationContext(), R.string.register_success, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void bindButtonClick() {
        btnRegister.setOnClickListener(v -> viewModel.register(
                etRegisterAccount.getText().toString().trim(),
                etRegisterPwd.getText().toString().trim(),
                etRegisterConfirmPwd.getText().toString().trim()));

        btnBackLogin.setOnClickListener(v -> finish());
    }
}
