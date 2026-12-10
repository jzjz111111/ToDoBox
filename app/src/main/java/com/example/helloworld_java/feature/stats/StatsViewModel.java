package com.example.helloworld_java.feature.stats;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.data.local.dao.PomodoroRecordDao;
import com.example.helloworld_java.data.local.entity.PomodoroRecord;
import com.example.helloworld_java.data.repository.PomodoroRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 效率页：只负责「统计数据的查询」。
 *
 * <p>这里原本还养着第二个番茄钟计时器（和专注页那套并行），
 * 结果是同一次专注可能被记两遍。现在计时器只保留在
 * {@link com.example.helloworld_java.feature.focus.FocusViewModel} 一处，
 * 效率页退化为纯读取：从 {@link PomodoroRepository} 查聚合结果，交给界面显示。</p>
 *
 * <p>这样职责就单一了：谁产生数据（专注页），谁展示数据（效率页），
 * 两边都不再持有对方需要的状态。</p>
 */
public class StatsViewModel extends ViewModel {

    private final PomodoroRepository repository;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    private final MutableLiveData<Long> averageDailyDurationLiveData = new MutableLiveData<>(0L);

    public StatsViewModel(PomodoroRepository repository) {
        this.repository = repository;
    }

    /** 页面每次回到前台时刷新一次平均值（其余 LiveData 是 Room 的观察者，会自动更新） */
    public void loadStatistics() {
        loadAverageDailyDuration();
    }

    private String getToday() {
        return dateFormat.format(new Date());
    }

    public LiveData<Integer> getTodayCompletedCount() {
        return repository.getCompletedCountByDate(getToday());
    }

    public LiveData<Long> getTodayDuration() {
        return repository.getTotalDurationByDate(getToday());
    }

    public LiveData<Integer> getTotalCompletedCount() {
        return repository.getTotalCompletedCount();
    }

    public LiveData<Long> getTotalDuration() {
        return repository.getTotalDuration();
    }

    public LiveData<Integer> getStreakDays() {
        return repository.getStreakDays();
    }

    public LiveData<List<PomodoroRecord>> getTodayRecords() {
        return repository.getRecordsByDate(getToday());
    }

    public LiveData<PomodoroRecordDao.BestDayRecord> getBestDayRecord() {
        return repository.getBestDayRecord();
    }

    public LiveData<Long> getAverageDailyDuration() {
        Long currentValue = averageDailyDurationLiveData.getValue();
        if (currentValue != null && currentValue == 0L) {
            loadAverageDailyDuration();
        }
        return averageDailyDurationLiveData;
    }

    private void loadAverageDailyDuration() {
        repository.loadAverageDailyDuration(averageDailyDurationLiveData::setValue);
    }
}
