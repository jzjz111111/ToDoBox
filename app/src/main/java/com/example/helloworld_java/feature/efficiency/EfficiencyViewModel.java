package com.example.helloworld_java.feature.efficiency;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.common.UiText;
import com.example.helloworld_java.R;
import com.example.helloworld_java.data.local.dao.TomatoRecordDao;
import com.example.helloworld_java.data.local.entity.TomatoRecord;
import com.example.helloworld_java.data.repository.TomatoRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 效率页：统计数据的查询 + 页面那个番茄钟计时器的全部状态。
 *
 * <p>计时器的字段（起始时刻、已过秒数、是否在跑）以前放在 Fragment 里，
 * Fragment 随底部导航切换被销毁时它们就跟着没了，所以切走再切回来会归零、
 * 也不会产生记录。现在这些状态放进 ViewModel：ViewModel 挂在 Activity 上，
 * Fragment 的 View 销毁重建它仍然活着，计时继续走。</p>
 *
 * <p>时间基准用 {@link SystemClock#elapsedRealtime()} 而不是“每次回调 +1 秒”。
 * 后者依赖回调准时，一旦系统把回调延迟 300ms，秒数就会永久少算；
 * 前者每次都用“现在 - 开始时刻”重新算，即使回调晚了，下一次也会自动纠正。</p>
 */
public class EfficiencyViewModel extends ViewModel {

    /** 一个完整番茄钟的秒数 */
    public static final int TOMATO_SECONDS = 25 * 60;

    /** 至少专注这么久才值得写一条记录（与原逻辑保持一致：5 分钟） */
    private static final int MIN_SAVE_SECONDS = 5 * 60;

    /** 刷新间隔：200ms 取一次，界面按秒显示也不会出现跳秒 */
    private static final long TICK_INTERVAL = 200L;

    private final TomatoRepository repository;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    /* ---------- 统计数据 ---------- */

    private final MutableLiveData<String> todayDate = new MutableLiveData<>();
    private final MutableLiveData<Long> averageDailyDurationLiveData = new MutableLiveData<>(0L);

    /* ---------- 计时器状态 ---------- */

    private final MutableLiveData<Integer> elapsedSeconds = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> running = new MutableLiveData<>(false);
    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();

    private final Handler handler = new Handler(Looper.getMainLooper());

    /** 本轮开始时的 elapsedRealtime 基准 */
    private long startAtElapsed = 0L;

    /** 本轮开始时的墙上时间，用于写记录的 start_time */
    private long sessionStartWall = 0L;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            int elapsed = currentSeconds();
            if (elapsed >= TOMATO_SECONDS) {
                publishSeconds(TOMATO_SECONDS);
                finishTomato();
            } else {
                publishSeconds(elapsed);
                handler.postDelayed(this, TICK_INTERVAL);
            }
        }
    };

    public EfficiencyViewModel(TomatoRepository repository) {
        this.repository = repository;
    }

    /* ================= 计时器 ================= */

    public LiveData<Integer> getElapsedSeconds() {
        return elapsedSeconds;
    }

    public LiveData<Boolean> isRunning() {
        return running;
    }

    public LiveData<Event<UiText>> getMessage() {
        return message;
    }

    /** 按钮点击：没跑就开，在跑就停 */
    public void toggleTimer() {
        if (isRunningNow()) {
            stopTomato();
        } else {
            startTomato();
        }
    }

    private void startTomato() {
        if (isRunningNow()) {
            return;
        }
        startAtElapsed = SystemClock.elapsedRealtime();
        sessionStartWall = System.currentTimeMillis();
        publishSeconds(0);
        running.setValue(true);
        message.setValue(new Event<>(UiText.of(R.string.message_focus_started)));
        handler.post(ticker);
    }

    private void stopTomato() {
        if (!isRunningNow()) {
            return;
        }
        handler.removeCallbacks(ticker);
        running.setValue(false);

        int seconds = currentSeconds();
        int minutes = seconds / 60;
        if (seconds >= MIN_SAVE_SECONDS) {
            saveRecord(seconds, false);
            message.setValue(new Event<>(UiText.of(R.string.message_focus_interrupted, minutes)));
        } else {
            message.setValue(new Event<>(UiText.of(R.string.message_focus_too_short)));
        }

        publishSeconds(0);
        sessionStartWall = 0L;
    }

    private void finishTomato() {
        handler.removeCallbacks(ticker);
        running.setValue(false);

        saveRecord(TOMATO_SECONDS, true);
        message.setValue(new Event<>(UiText.of(R.string.message_tomato_done)));

        publishSeconds(0);
        sessionStartWall = 0L;
    }

    /** 当前这一轮已经过了多少秒 */
    private int currentSeconds() {
        if (startAtElapsed == 0L) {
            return 0;
        }
        long elapsed = (SystemClock.elapsedRealtime() - startAtElapsed) / 1000L;
        return (int) Math.max(0L, Math.min(elapsed, TOMATO_SECONDS));
    }

    private boolean isRunningNow() {
        Boolean value = running.getValue();
        return value != null && value;
    }

    private void publishSeconds(int seconds) {
        Integer old = elapsedSeconds.getValue();
        if (old == null || old != seconds) {
            elapsedSeconds.setValue(seconds);
        }
    }

    /** 组装并保存一条番茄记录 */
    private void saveRecord(int seconds, boolean completed) {
        long now = System.currentTimeMillis();
        long startWall = sessionStartWall > 0L ? sessionStartWall : now - seconds * 1000L;

        TomatoRecord record = new TomatoRecord();
        record.setRecordDate(dateFormat.format(new Date(now)));
        record.setStartTime(timeFormat.format(new Date(startWall)));
        record.setEndTime(timeFormat.format(new Date(now)));
        record.setDuration(seconds * 1000L);
        record.setStatus(completed ? TomatoRecord.STATUS_COMPLETED : TomatoRecord.STATUS_INTERRUPTED);

        repository.insert(record, new TomatoRepository.OnDone<Void>() {
            @Override
            public void onDone(Void ignored) {
                // 成功时不需要额外动作：LiveData 查询会自动把新记录推到界面
            }

            @Override
            public void onError(Exception e) {
                message.setValue(new Event<>(UiText.of(R.string.message_record_save_failed)));
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        handler.removeCallbacksAndMessages(null);
        // Activity 真正结束时如果还在一轮专注中，把已经专注的部分记下来，避免白干
        if (isRunningNow() && currentSeconds() >= MIN_SAVE_SECONDS) {
            saveRecord(currentSeconds(), false);
        }
        running.setValue(false);
    }

    /* ================= 统计数据 ================= */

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
