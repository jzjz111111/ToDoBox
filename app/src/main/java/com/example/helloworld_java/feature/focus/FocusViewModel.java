package com.example.helloworld_java.feature.focus;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.R;
import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.common.UiText;
import com.example.helloworld_java.data.local.entity.TomatoRecord;
import com.example.helloworld_java.data.repository.TomatoRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 专注模式的状态持有者。
 *
 * <p>计时器、剩余时间、工作/休息阶段、今日番茄数全部放在这里，
 * Fragment 只负责“看”和“转发点击”。这样 Fragment 因为转屏、切换底部导航
 * 而销毁重建时，计时不会中断，进度也不会归零。</p>
 *
 * <p>使用 SystemClock.elapsedRealtime() 作为基准计算剩余时间，即使某几次
 * 回调被系统延迟，下一次 tick 也会自动纠正，不会越走越慢。</p>
 */
public class FocusViewModel extends ViewModel {

    public static final long WORK_TIME = 25 * 60 * 1000L;   // 25 分钟工作
    public static final long BREAK_TIME = 5 * 60 * 1000L;   // 5 分钟休息

    private static final long TICK_INTERVAL = 200L;         // 刷新间隔

    private final MutableLiveData<Long> timeLeft = new MutableLiveData<>(WORK_TIME);
    private final MutableLiveData<Integer> progress = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> running = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> workMode = new MutableLiveData<>(true);
    private final MutableLiveData<Integer> todayCount = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> statusRes = new MutableLiveData<>(R.string.ready_to_start);
    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TomatoRepository repository;

    private long totalMillis = WORK_TIME;        // 当前阶段的完整时长
    private long leftMillis = WORK_TIME;         // 当前阶段剩余时长
    private long endAtElapsed = 0L;              // 计时结束时刻（elapsedRealtime 基准）
    private long sessionStartWall = 0L;          // 本轮开始的墙上时间，用于写记录

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            long left = endAtElapsed - SystemClock.elapsedRealtime();
            if (left <= 0L) {
                publish(0L);
                finishSession();
            } else {
                publish(left);
                handler.postDelayed(this, TICK_INTERVAL);
            }
        }
    };

    public FocusViewModel(TomatoRepository repository) {
        this.repository = repository;
        refreshTodayCount();
    }

    /* ---------------- 对外暴露的状态 ---------------- */

    public LiveData<Long> getTimeLeft() {
        return timeLeft;
    }

    public LiveData<Integer> getProgress() {
        return progress;
    }

    public LiveData<Boolean> getRunning() {
        return running;
    }

    /** true = 工作阶段，false = 休息阶段 */
    public LiveData<Boolean> getWorkMode() {
        return workMode;
    }

    public LiveData<Integer> getTodayCount() {
        return todayCount;
    }

    /** 状态文案的字符串资源 id，交给 Fragment 用 getString 解析 */
    public LiveData<Integer> getStatusRes() {
        return statusRes;
    }

    /** 一次性提示：写记录失败等 */
    public LiveData<Event<UiText>> getMessage() {
        return message;
    }

    /* ---------------- 用户操作 ---------------- */

    public void startOrResume() {
        if (Boolean.TRUE.equals(running.getValue())) {
            return;
        }
        if (leftMillis <= 0L) {
            leftMillis = totalMillis;
        }
        if (sessionStartWall == 0L) {
            sessionStartWall = System.currentTimeMillis();
        }
        endAtElapsed = SystemClock.elapsedRealtime() + leftMillis;
        running.setValue(true);
        statusRes.setValue(Boolean.TRUE.equals(workMode.getValue())
                ? R.string.focus_status_working
                : R.string.focus_status_break);
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    public void pause() {
        if (!Boolean.TRUE.equals(running.getValue())) {
            return;
        }
        long left = endAtElapsed - SystemClock.elapsedRealtime();
        handler.removeCallbacks(ticker);
        running.setValue(false);
        publish(Math.max(left, 0L));
        statusRes.setValue(R.string.focus_status_paused);
        // 暂停不写库：按产品决策（方案 B），暂停只是“停表”，只有主动重置才算中断。
        // 否则用户回一条消息就产生一条 interrupted 记录，统计会失真。
        // 开始时刻 sessionStartWall 保留，恢复时继续累计。
    }

    public void reset() {
        boolean started = sessionStartWall != 0L || leftMillis < totalMillis;
        handler.removeCallbacks(ticker);
        if (started) {
            saveInterruptedRecord();
        }
        running.setValue(false);
        workMode.setValue(true);
        totalMillis = WORK_TIME;
        leftMillis = WORK_TIME;
        sessionStartWall = 0L;
        publish(WORK_TIME);
        statusRes.setValue(R.string.ready_to_start);
    }

    /** Fragment 每次回到前台都刷新一次今日完成数（可能被效率页改过数据） */
    public void refreshTodayCount() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        repository.loadTodayCount(today, todayCount::setValue);
    }

    /* ---------------- 内部逻辑 ---------------- */

    private void publish(long left) {
        leftMillis = left;
        timeLeft.setValue(left);
        int percent = (int) ((totalMillis - left) * 100 / totalMillis);
        progress.setValue(Math.min(Math.max(percent, 0), 100));
    }

    /** 一个阶段走完（工作结束或休息结束） */
    private void finishSession() {
        handler.removeCallbacks(ticker);
        running.setValue(false);

        if (Boolean.TRUE.equals(workMode.getValue())) {
            saveCompletedRecord();
            Integer current = todayCount.getValue();
            todayCount.setValue((current == null ? 0 : current) + 1);

            workMode.setValue(false);
            totalMillis = BREAK_TIME;
            leftMillis = BREAK_TIME;
            statusRes.setValue(R.string.focus_status_break_done);
        } else {
            workMode.setValue(true);
            totalMillis = WORK_TIME;
            leftMillis = WORK_TIME;
            statusRes.setValue(R.string.focus_status_ready_new);
        }
        sessionStartWall = 0L;
        publish(leftMillis);
    }

    private void saveCompletedRecord() {
        insertRecord(sessionStartWall, WORK_TIME, TomatoRecord.STATUS_COMPLETED);
    }

    private void saveInterruptedRecord() {
        if (sessionStartWall == 0L || leftMillis >= totalMillis) {
            return;
        }
        long duration = Math.max(totalMillis - leftMillis, 0L);
        insertRecord(sessionStartWall, duration, TomatoRecord.STATUS_INTERRUPTED);
        // 清掉起点，避免“暂停后再重置”重复写两条中断记录
        sessionStartWall = 0L;
    }

    private void insertRecord(long startWall, long duration, int status) {
        if (startWall <= 0L || duration <= 0L) {
            return;
        }
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        Date now = new Date();

        TomatoRecord record = new TomatoRecord();
        record.setRecordDate(dateFormat.format(now));
        record.setStartTime(timeFormat.format(new Date(startWall)));
        record.setEndTime(timeFormat.format(now));
        record.setDuration(duration);
        record.setStatus(status);

        repository.insert(record, new TomatoRepository.OnDone<Void>() {
            @Override
            public void onDone(Void ignored) {
                // 成功无需处理
            }

            @Override
            public void onError(Exception e) {
                message.setValue(new Event<>(UiText.of(R.string.message_focus_record_failed)));
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        handler.removeCallbacksAndMessages(null);
    }
}
