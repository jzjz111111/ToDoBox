package com.example.helloworld_java.feature.profile;

import static android.app.Activity.RESULT_OK;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.di.ViewModelFactory;
import com.example.helloworld_java.feature.auth.LoginActivity;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.data.model.UserProfile;
import com.example.helloworld_java.data.repository.UserRepository;
import com.example.helloworld_java.feature.settings.SettingsActivity;
import com.example.helloworld_java.feature.location.LocationActivity;

import java.io.File;

/**
 * 个人中心界面。
 *
 * <p>改造前它在主线程里读写头像文件、读写 SharedPreferences、自己拼用户信息。
 * 现在这些都在 {@link ProfileViewModel} 与 {@code UserRepository} 里，
 * 本类只做：选图、显示、跳转。</p>
 */
public class ProfileFragment extends Fragment {

    private TextView tvUsername;
    private TextView tvEmail;
    private Button btnLogout;

    // 这四行在布局里是「可点击的 LinearLayout 行」，不是卡片本身，
    // 只用到 setOnClickListener，所以声明成 View 即可。
    private View rowEditProfile;
    private View rowChangePassword;
    private View rowSettings;
    private View rowLocation;

    private ImageView ivAvatar;
    private Uri imageUri;

    private ActivityResultLauncher<Intent> editProfileLauncher;
    private ActivityResultLauncher<Uri> takePhotoLauncher;
    private ActivityResultLauncher<String> pickImageLauncher;

    private ProfileViewModel viewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new ProfileViewModel(
                        UserRepository.getInstance(requireContext()))))
                .get(ProfileViewModel.class);

        takePhotoLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                result -> {
                    if (result) {
                        ivAvatar.setImageURI(imageUri);
                        viewModel.onAvatarPicked(imageUri);
                    }
                });

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        ivAvatar.setImageURI(uri);
                        viewModel.onAvatarPicked(uri);
                    }
                });

        editProfileLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        viewModel.refresh();
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        initViews(view);
        observeViewModel();
        setupClickListeners();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    private void initViews(View view) {
        ivAvatar = view.findViewById(R.id.iv_avatar);
        tvUsername = view.findViewById(R.id.tv_username);
        tvEmail = view.findViewById(R.id.tv_email);
        btnLogout = view.findViewById(R.id.btn_logout);
        rowEditProfile = view.findViewById(R.id.row_edit_profile);
        rowChangePassword = view.findViewById(R.id.row_change_password);
        rowSettings = view.findViewById(R.id.row_settings);
        rowLocation = view.findViewById(R.id.my_location);
    }

    private void observeViewModel() {
        viewModel.getProfile().observe(getViewLifecycleOwner(), this::renderProfile);

        viewModel.getMessage().observe(getViewLifecycleOwner(), event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null && getContext() != null) {
                Toast.makeText(getContext(), text.resolve(requireContext()), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getLoggedOut().observe(getViewLifecycleOwner(), event -> {
            Boolean done = event == null ? null : event.getContentIfNotHandled();
            if (done == null || !done) {
                return;
            }
            Toast.makeText(getContext(), "已退出登录", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            requireActivity().finish();
        });
    }

    private void renderProfile(UserProfile profile) {
        if (profile == null) {
            return;
        }
        tvUsername.setText(profile.getUsername());
        tvEmail.setText(profile.getEmail());

        if (profile.hasAvatarFile()) {
            File avatarFile = new File(profile.getAvatarPath());
            if (avatarFile.exists()) {
                ivAvatar.setImageURI(Uri.fromFile(avatarFile));
                return;
            }
        }
        ivAvatar.setImageResource(R.drawable.img_default_avatar);
    }

    private void setupClickListeners() {
        ivAvatar.setOnClickListener(v -> showAvatarPickerDialog());
        btnLogout.setOnClickListener(v -> viewModel.logout());

        rowEditProfile.setOnClickListener(v ->
                editProfileLauncher.launch(new Intent(requireContext(), EditProfileActivity.class)));
        rowChangePassword.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ChangePasswordActivity.class)));
        rowSettings.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));
        rowLocation.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LocationActivity.class)));
    }

    private void showAvatarPickerDialog() {
        String[] options = {getString(R.string.take_photo), getString(R.string.pick_from_gallery)};
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.change_avatar)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        dispatchTakePhotoIntent();
                    } else {
                        pickImageLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void dispatchTakePhotoIntent() {
        File photoFile = new File(requireContext().getCacheDir(), "avatar_tmp.jpg");
        imageUri = FileProvider.getUriForFile(requireContext(),
                "com.example.helloworld_java.provider", photoFile);
        takePhotoLauncher.launch(imageUri);
    }
}
