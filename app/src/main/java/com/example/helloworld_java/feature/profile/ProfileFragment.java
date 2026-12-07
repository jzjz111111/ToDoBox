package com.example.helloworld_java.feature.profile;
import static android.app.Activity.RESULT_OK;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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
import androidx.cardview.widget.CardView;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.example.helloworld_java.R;
import com.example.helloworld_java.feature.profile.ChangePasswordActivity;
import com.example.helloworld_java.feature.profile.EditProfileActivity;
import com.example.helloworld_java.map.LocationActivity;
import com.example.helloworld_java.auth.LoginActivity;
import com.example.helloworld_java.feature.settings.SettingsActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class ProfileFragment extends Fragment {
    private TextView tvUsername, tvEmail;
    private Button btnLogout;

    private CardView cardEditProfile, cardChangePassword,cardSettings,cardLocation;
    private ActivityResultLauncher<Intent> editProfileLauncher;
    private ImageView ivAvatar;
    private Uri imageUri;
    private ActivityResultLauncher<Uri> takePhotoLauncher;
    private ActivityResultLauncher<String> pickImageLauncher;
    private static final int TAKE_PHOTO=1;


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        takePhotoLauncher=registerForActivityResult(
                    new ActivityResultContracts.TakePicture(),
                        result->{
                    if(result){
                        ivAvatar.setImageURI(imageUri);
                        saveAvatarToInternalStorage(imageUri);
                    }
                });
        pickImageLauncher=registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri->{
                    if(uri!=null){
                        ivAvatar.setImageURI(uri);
                        saveAvatarToInternalStorage(uri);
                    }
                });
        editProfileLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        loadUserData();
                    }
                });
    }

    private String saveAvatarToInternalStorage(Uri imageUri) {
        try{
            File avatarFile=new File(requireContext().getFilesDir(),"user_avatar.jpg");
            try(InputStream input=requireContext().getContentResolver().openInputStream(imageUri);
                OutputStream output=new FileOutputStream(avatarFile)){
                byte[]buffer=new byte[4096];
                int bytesRead;
                while((bytesRead=input.read(buffer))!=-1){
                    output.write(buffer,0,bytesRead);
                }
            }
            SharedPreferences spAvatar=requireContext().getSharedPreferences("user_info", Context.MODE_PRIVATE);
            spAvatar.edit().putString("current_avatar",avatarFile.getAbsolutePath()).apply();
            return avatarFile.getAbsolutePath();
        }
        catch (Exception e){
            e.printStackTrace();
            Toast.makeText(getContext(),"保存头像失败",Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        initViews(view);
        loadUserData();
        setupClickListeners();
        return view;
    }

    private void initViews(View view) {
        ivAvatar=view.findViewById(R.id.iv_avatar);
        tvUsername = view.findViewById(R.id.tv_username);
        tvEmail = view.findViewById(R.id.tv_email);
        btnLogout = view.findViewById(R.id.btn_logout);
        cardEditProfile = view.findViewById(R.id.card_edit_profile);
        cardChangePassword = view.findViewById(R.id.card_change_password);
        cardSettings=view.findViewById(R.id.card_settings);
        cardLocation=view.findViewById(R.id.my_location);
    }

    private void loadUserData() {
        // 从SharedPreferences加载用户信息
        //current_user是登录界面尾部设置的键，在同一个文件“user_info”
        SharedPreferences userSp = requireContext().getSharedPreferences("user_info", 0);
        String username = userSp.getString("current_user", "用户名");
        String email = userSp.getString("current_email", username + "@example.com");
        tvUsername.setText(username);
        tvEmail.setText(email);
        String avatarPath=userSp.getString("current_avatar",null);
        if(avatarPath!=null){
            File imgFile=new File(avatarPath);
            if(imgFile.exists()){
                ivAvatar.setImageURI(Uri.fromFile(imgFile));
            }else{
                ivAvatar.setImageResource(R.drawable.img_20251218_101555);
            }
        }else{
            ivAvatar.setImageResource(R.drawable.img_20251218_101555);
        }
    }

    private void setupClickListeners() {
        ivAvatar.setOnClickListener(v->showAvatarPickerDialog());
        btnLogout.setOnClickListener(v -> logout());
        cardEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), EditProfileActivity.class);
            editProfileLauncher.launch(intent);
        });
        cardChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ChangePasswordActivity.class);
            startActivity(intent);
        });
        cardSettings.setOnClickListener(v -> {
            Intent intent =new Intent(requireContext(), SettingsActivity.class);
            startActivity(intent);
        });
        cardLocation.setOnClickListener(v->{
            Intent intent=new Intent(requireContext(), LocationActivity.class);
            startActivity(intent);
        });
    }

    private void showAvatarPickerDialog() {
        String[]options={"拍照","从相册选择"};
        new AlertDialog.Builder(requireContext())
                .setTitle("更换头像")
                .setItems(options,(dialog,which)->{
                    if(which==0){
                        dispatchTakePhotoIntent();
                    }else{
                        pickImageLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void dispatchTakePhotoIntent() {
        File photoFile=new File(requireContext().getCacheDir(),"avatar_tmp.jpg");
        imageUri=FileProvider.getUriForFile(requireContext(), "com.example.helloworld_java.provider",photoFile);
        takePhotoLauncher.launch(imageUri);
    }


    private void logout() {
        SharedPreferences autoLoginSp = requireContext().getSharedPreferences("auto_login", 0);
        autoLoginSp.edit().clear().apply();
        Toast.makeText(getContext(), "已退出登录", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        requireActivity().finish();
    }
}
