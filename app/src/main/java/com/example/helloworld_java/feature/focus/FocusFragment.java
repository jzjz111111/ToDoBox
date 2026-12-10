package com.example.helloworld_java.feature.focus;

import com.example.helloworld_java.databinding.FragmentFocusBinding;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.di.ViewModelFactory;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.data.repository.PomodoroRepository;
import com.example.helloworld_java.domain.PomodoroConfig;
import com.example.helloworld_java.data.platform.reminder.AndroidFocusPhaseGateway;
import com.example.helloworld_java.ui.widget.CircleProgressView;

import java.util.Locale;

/**
 * 专注模式界面。
 *
 * <p>这里只做三件事：找控件、观察 ViewModel 的 LiveData、把点击转发给 ViewModel。
 * 计时、状态切换、写数据库都在 {@link FocusViewModel} 里，所以本 Fragment
 * 被销毁重建（转屏、切底部导航、进后台回来）都不会影响计时。</p>
 */
public class FocusFragment extends Fragment {
    private FragmentFocusBinding binding;

    private static final int COLOR_WORK = 0xFFFF5722;   // 工作阶段：橙色
    private static final int COLOR_BREAK = 0xFF4CAF50;  // 休息阶段：绿色

    private TextView tvStatus;
    private TextView tvTodayCount;
    private TextView tvRound;
    private Button btnStart;
    private Button btnPause;
    private Button btnReset;
    private CircleProgressView circleProgress;

    private FocusViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFocusBinding.inflate(inflater, container, false);
        View view = binding.getRoot();
        initViews(view);
        // 作用域挂在 Activity 上：切到别的 Tab 时本 Fragment 会销毁，
        // 但 ViewModel 还在，计时继续走。
        viewModel = new ViewModelProvider(requireActivity(),
                ViewModelFactory.of(() -> new FocusViewModel(
                        PomodoroRepository.getInstance(requireContext()),
                        new AndroidFocusPhaseGateway(requireContext()))))
                .get(FocusViewModel.class);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        observeViewModel();
        setupClickListeners();
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshTodayCount();
    }

    private void initViews(View view) {
        tvStatus = binding.tvStatus;
        tvTodayCount = binding.tvTodayCount;
        tvRound = binding.tvRound;
        btnStart = binding.btnStart;
        btnPause = binding.btnPause;
        btnReset = binding.btnReset;
        circleProgress = binding.circleProgress;
        circleProgress.setMaxProgress(100);
    }

    private void setupClickListeners() {
        btnStart.setOnClickListener(v -> viewModel.startOrResume());
        btnPause.setOnClickListener(v -> viewModel.pause());
        btnReset.setOnClickListener(v -> viewModel.reset());
    }

    private void observeViewModel() {
        viewModel.getTimeLeft().observe(getViewLifecycleOwner(), this::renderTime);
        viewModel.getProgress().observe(getViewLifecycleOwner(),
                value -> circleProgress.setProgress(value == null ? 0 : value));
        viewModel.getWorkMode().observe(getViewLifecycleOwner(),
                work -> circleProgress.setProgressColor(Boolean.TRUE.equals(work) ? COLOR_WORK : COLOR_BREAK));
        viewModel.getRunning().observe(getViewLifecycleOwner(), this::renderButtons);
        viewModel.getStatusRes().observe(getViewLifecycleOwner(),
                resId -> tvStatus.setText(resId == null ? R.string.ready_to_start : resId));
        viewModel.getTodayCount().observe(getViewLifecycleOwner(),
                count -> tvTodayCount.setText(String.valueOf(count == null ? 0 : count)));
        viewModel.getCurrentRound().observe(getViewLifecycleOwner(),
                round -> tvRound.setText(getString(R.string.focus_round_format,
                        round == null ? 1 : round, PomodoroConfig.ROUNDS_PER_CYCLE)));

        viewModel.getMessage().observe(getViewLifecycleOwner(), event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null && getContext() != null) {
                Toast.makeText(getContext(), text.resolve(requireContext()), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderTime(Long millis) {
        long seconds = ((millis == null ? 0L : millis) + 999L) / 1000L;  // 向上取整，避免最后一秒提前跳 00:00
        circleProgress.setText(String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60));
    }

    private void renderButtons(Boolean isRunning) {
        boolean running = Boolean.TRUE.equals(isRunning);
        btnStart.setEnabled(!running);
        btnPause.setEnabled(running);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
