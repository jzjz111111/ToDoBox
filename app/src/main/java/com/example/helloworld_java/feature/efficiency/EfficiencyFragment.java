package com.example.helloworld_java.feature.efficiency;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.app.ViewModelFactory;
import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.common.UiText;
import com.example.helloworld_java.data.local.entity.TomatoRecord;
import com.example.helloworld_java.data.repository.TomatoRepository;
import com.example.helloworld_java.ui.format.TimeFormatter;

import java.util.List;
import java.util.Locale;

/**
 * 效率页的“显示层”。
 *
 * <p>它现在只做三件事：把布局上的控件找出来、把 ViewModel 的状态画到控件上、
 * 把按钮点击转发给 ViewModel。计时器、记录写入、统计查询全部在
 * {@link EfficiencyViewModel} 里，所以本类没有任何可丢失的业务状态。</p>
 */
public class EfficiencyFragment extends Fragment {

    private Button btnStartFocus;
    private TextView tvTodayTomatoCount, tvTodayDuration;
    private TextView tvTotalTomatoCount, tvTotalDuration, tvAverageDailyDuration, tvStreakDays;
    private TextView tvBestRecord, tvTodayRecords;

    private EfficiencyViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_efficiency, container, false);
        initViews(view);
        initViewModel();
        setupButton();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.loadStatistics();
    }

    private void initViews(View view) {
        btnStartFocus = view.findViewById(R.id.btn_start_focus);
        tvTodayTomatoCount = view.findViewById(R.id.tv_today_tomato_count);
        tvTodayDuration = view.findViewById(R.id.tv_today_duration);
        tvTotalTomatoCount = view.findViewById(R.id.tv_total_tomato_count);
        tvTotalDuration = view.findViewById(R.id.tv_total_duration);
        tvStreakDays = view.findViewById(R.id.tv_streak_days);
        tvBestRecord = view.findViewById(R.id.tv_best_record);
        tvTodayRecords = view.findViewById(R.id.tv_today_records);
        tvAverageDailyDuration = view.findViewById(R.id.tv_avg_daily_duration);
    }

    private void initViewModel() {
        // 取 Activity 作用域的 ViewModel：切 Tab 时 Fragment 的 View 会销毁，但这个对象不会
        // Activity 作用域：切走再切回来，计时器还在跑
        viewModel = new ViewModelProvider(requireActivity(),
                ViewModelFactory.of(() -> new EfficiencyViewModel(
                        TomatoRepository.getInstance(requireContext()))))
                .get(EfficiencyViewModel.class);
        observeData();
    }

    private void observeData() {
        viewModel.getTodayCompletedCount().observe(getViewLifecycleOwner(), count -> {
            if (count != null) tvTodayTomatoCount.setText(String.valueOf(count));
        });
        viewModel.getTodayDuration().observe(getViewLifecycleOwner(), duration -> {
            if (duration != null) tvTodayDuration.setText(TimeFormatter.duration(requireContext(), duration));
        });
        viewModel.getTotalCompletedCount().observe(getViewLifecycleOwner(), count -> {
            if (count != null) tvTotalTomatoCount.setText(String.valueOf(count));
        });
        viewModel.getTotalDuration().observe(getViewLifecycleOwner(), duration -> {
            if (duration != null) tvTotalDuration.setText(TimeFormatter.duration(requireContext(), duration));
        });
        viewModel.getStreakDays().observe(getViewLifecycleOwner(), days -> {
            if (days != null) {
                tvStreakDays.setText(getString(R.string.streak_days, days));
            }
        });
        viewModel.getTodayRecords().observe(getViewLifecycleOwner(), this::updateTodayRecords);
        viewModel.getBestDayRecord().observe(getViewLifecycleOwner(), best -> {
            if (best != null && best.count > 0) {
                tvBestRecord.setText(getString(R.string.best_record_count, best.count));
            }
        });
        viewModel.getAverageDailyDuration().observe(getViewLifecycleOwner(), averageDuration -> {
            if (averageDuration != null) {
                tvAverageDailyDuration.setText(TimeFormatter.duration(requireContext(), averageDuration));
            } else {
                tvAverageDailyDuration.setText(TimeFormatter.duration(requireContext(), 0L));
            }
        });

        // 计时器状态
        viewModel.getElapsedSeconds().observe(getViewLifecycleOwner(), seconds -> renderTimer());
        viewModel.isRunning().observe(getViewLifecycleOwner(), running -> renderTimer());

        // 一次性提示消息
        viewModel.getMessage().observe(getViewLifecycleOwner(), event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null && getContext() != null) {
                Toast.makeText(getContext(), text.resolve(requireContext()), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupButton() {
        btnStartFocus.setOnClickListener(v -> viewModel.toggleTimer());
    }

    /** 把 ViewModel 里的两个状态（是否在跑、已过秒数）画到按钮上 */
    private void renderTimer() {
        Boolean runningValue = viewModel.isRunning().getValue();
        Integer secondsValue = viewModel.getElapsedSeconds().getValue();

        boolean running = runningValue != null && runningValue;
        int seconds = secondsValue == null ? 0 : secondsValue;

        if (running) {
            btnStartFocus.setText(String.format(Locale.getDefault(),
                    "%02d:%02d", seconds / 60, seconds % 60));
            btnStartFocus.setBackgroundColor(0xFFFF5722);
        } else {
            btnStartFocus.setText(R.string.start_tomato_clock);
            btnStartFocus.setBackgroundColor(0xFF4CAF50);
        }
    }

    private void updateTodayRecords(List<TomatoRecord> records) {
        if (records == null || records.isEmpty()) {
            tvTodayRecords.setText(R.string.no_record);
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (TomatoRecord record : records) {
            String emoji = record.isCompleted() ? "✅" : "⏸️";
            sb.append(emoji)
                    .append(" ")
                    .append(TimeFormatter.timeRange(record.getStartTime(), record.getEndTime()))
                    .append(" - ")
                    .append(TimeFormatter.durationMinutes(record.getDuration()))
                    .append(getString(R.string.minutes))
                    .append("\n");
        }
        if (sb.length() > 0) {
            sb.deleteCharAt(sb.length() - 1);
        }
        tvTodayRecords.setText(sb.toString());
    }
}
