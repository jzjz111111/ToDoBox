package com.example.helloworld_java.feature.profile;

import com.example.helloworld_java.databinding.ActivityChangePasswordBinding;
import android.os.Bundle;

import com.example.helloworld_java.ui.theme.ThemeManager;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.di.ViewModelFactory;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.data.repository.UserRepository;
import com.google.android.material.textfield.TextInputEditText;

/**
 * 修改密码：三项校验（原密码、新密码规则、两次一致）全部交给仓库，界面只转发。
 */
public class ChangePasswordActivity extends AppCompatActivity {
    private ActivityChangePasswordBinding binding;

    private TextInputEditText etOldPwd;
    private TextInputEditText etNewPwd;
    private TextInputEditText etConfirmPwd;
    private Button btnSavePwd;
    private Button btnReturn;

    private ChangePasswordViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        binding = ActivityChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        initViews();
        initViewModel();
        bindClickListeners();
    }

    private void initViews() {
        btnReturn = binding.btnReturn;
        etOldPwd = binding.etOldPwd;
        etNewPwd = binding.etNewPwd;
        etConfirmPwd = binding.etConfirmPwd;
        btnSavePwd = binding.btnSavePwd;
    }

    private void initViewModel() {
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new ChangePasswordViewModel(
                        UserRepository.getInstance(this))))
                .get(ChangePasswordViewModel.class);

        viewModel.getMessage().observe(this, event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null) {
                Toast.makeText(this, text.resolve(this), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getChanged().observe(this, event -> {
            Boolean changed = event == null ? null : event.getContentIfNotHandled();
            if (changed == null || !changed) {
                return;
            }
            Toast.makeText(this, R.string.password_changed, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void bindClickListeners() {
        btnReturn.setOnClickListener(v -> finish());
        btnSavePwd.setOnClickListener(v -> viewModel.changePassword(
                textOf(etOldPwd),
                textOf(etNewPwd),
                textOf(etConfirmPwd)));
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
