package com.example.helloworld_java.feature.profile;

import com.example.helloworld_java.databinding.ActivityEditProfileBinding;
import android.content.Intent;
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
 * 编辑资料：回填由 ViewModel 提供，保存规则由仓库判断，本类只做显示与跳转。
 */
public class EditProfileActivity extends AppCompatActivity {
    private ActivityEditProfileBinding binding;

    private TextInputEditText etUsername;
    private TextInputEditText etEmail;
    private Button btnSave;
    private Button btnReturn;

    private EditProfileViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        initViews();
        initViewModel(savedInstanceState);
        bindClickListeners();
    }

    private void initViews() {
        etUsername = binding.etUsername;
        etEmail = binding.etEmail;
        btnSave = binding.btnSave;
        btnReturn = binding.btnReturn;
    }

    private void initViewModel(Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new EditProfileViewModel(
                        UserRepository.getInstance(this))))
                .get(EditProfileViewModel.class);

        // 只在首次进入时回填，避免转屏后把用户正在输入的内容覆盖掉
        if (savedInstanceState == null) {
            viewModel.getInitial().observe(this, profile -> {
                if (profile == null) {
                    return;
                }
                etUsername.setText(profile.getUsername());
                etEmail.setText(profile.getEmail());
            });
        }

        viewModel.getMessage().observe(this, event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null) {
                Toast.makeText(this, text.resolve(this), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getSaved().observe(this, event -> {
            Boolean saved = event == null ? null : event.getContentIfNotHandled();
            if (saved == null || !saved) {
                return;
            }
            Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK, new Intent());
            finish();
        });
    }

    private void bindClickListeners() {
        btnSave.setOnClickListener(v -> viewModel.save(
                etUsername.getText() == null ? "" : etUsername.getText().toString().trim(),
                etEmail.getText() == null ? "" : etEmail.getText().toString().trim()));
        btnReturn.setOnClickListener(v -> finish());
    }
}
