package com.example.helloworld_java.feature.stats;

import com.example.helloworld_java.databinding.FragmentStatsBinding;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.helloworld_java.R;
import com.example.helloworld_java.di.ViewModelFactory;
import com.example.helloworld_java.data.local.entity.PomodoroRecord;
import com.example.helloworld_java.data.repository.PomodoroRepository;
import com.example.helloworld_java.ui.format.TimeFormatter;

import java.util.List;

/**
 * 效率页的“显示层”，只做统计展示。
 *
 * <p>它只做三件事：把布局上的控件找出来、把 ViewModel 里的统计结果画上去、
 * 在回到前台时触发一次刷新。页面上不再有计时按钮 ——
 * 番茄钟只在专注页启动，避免同一段时间被两条线各记一次。</p>
 */
public class StatsFragment extends Fragment {
    private FragmentStatsBinding binding;

    private TextView tvTodayTomatoCount, tvTodayDuration;
    private TextView tvTotalTomatoCount, tvTotalDuration, tvAverageDailyDuration, tvStreakDays;
    private TextView tvBestRecord, tvTodayRecords;

    private StatsViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        View view = binding.getRoot();
        initViews(view);
        initViewModel();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.loadStatistics();
    }

    private void initViews(View view) {
        tvTodayTomatoCount = binding.tvTodayTomatoCount;
        tvTodayDuration = binding.tvTodayDuration;
        tvTotalTomatoCount = binding.tvTotalTomatoCount;
        tvTotalDuration = binding.tvTotalDuration;
        tvStreakDays = binding.tvStreakDays;
        tvBestRecord = binding.tvBestRecord;
        tvTodayRecords = binding.tvTodayRecords;
        tvAverageDailyDuration = binding.tvAvgDailyDuration;
    }

    private void initViewModel() {
        // 取 Activity 作用域的 ViewModel：切 Tab 时 Fragment 的 View 会销毁，但这个对象不会
        viewModel = new ViewModelProvider(requireActivity(),
                ViewModelFactory.of(() -> new StatsViewModel(
                        PomodoroRepository.getInstance(requireContext()))))
                .get(StatsViewModel.class);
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
    }

    private void updateTodayRecords(List<PomodoroRecord> records) {
        if (records == null || records.isEmpty()) {
            tvTodayRecords.setText(R.string.no_record);
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (PomodoroRecord record : records) {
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
