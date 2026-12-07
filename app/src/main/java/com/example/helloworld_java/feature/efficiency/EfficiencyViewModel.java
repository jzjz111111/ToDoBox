package com.example.helloworld_java.feature.efficiency;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.helloworld_java.data.local.dao.TomatoRecordDao;
import com.example.helloworld_java.data.local.entity.TomatoRecord;
import com.example.helloworld_java.data.repository.TomatoRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 效率页的状态与统计。
 *
 * <p>数据全部来自 {@link TomatoRepository}，本类不再持有 AppDatabase，
 * 也不再需要外部通过 {@code setDatabase(...)} 注入数据源。</p>
 */
public class EfficiencyViewModel extends AndroidViewModel {

    private final TomatoRepository repository;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    private final MutableLiveData<String> todayDate = new MutableLiveData<>();
    private final MutableLiveData<Long> averageDailyDurationLiveData = new MutableLiveData<>(0L);

    public EfficiencyViewModel(@NonNull Application application) {
        super(application);
        repository = TomatoRepository.getInstance(application);
    }

    public void loadStatistics() {
        todayDate.setValue(dateFormat.format(new Date()));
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

    public LiveData<List<TomatoRecord>> getTodayRecords() {
        return repository.getRecordsByDate(getToday());
    }

    public LiveData<TomatoRecordDao.BestDayRecord> getBestDayRecord() {
        return repository.getBestDayRecord();
    }

    /** 保存一条记录（页面结束番茄钟时调用） */
    public void saveRecord(TomatoRecord record) {
        repository.insert(record, null);
    }

    public LiveData<Long> getAverageDailyDuration() {
        // 首次调用时主动加载数据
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
