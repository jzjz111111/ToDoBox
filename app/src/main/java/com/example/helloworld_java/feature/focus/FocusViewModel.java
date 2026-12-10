package com.example.helloworld_java.feature.focus;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.R;
import com.example.helloworld_java.core.Event;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.data.local.entity.PomodoroRecord;
import com.example.helloworld_java.data.repository.PomodoroRepository;
import com.example.helloworld_java.domain.PomodoroConfig;
import com.example.helloworld_java.domain.reminder.FocusPhaseGateway;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 专注模式的状态持有者：实现标准番茄钟的三段式循环。
 *
 * <p>阶段流转（对应 {@link PomodoroConfig}）：</p>
 * <pre>
 *   工作 25 分钟 ──完成──▶ 短休息 5 分钟 ──结束──▶ 工作 25 分钟 ──…
 *        │                                            （累计 4 个番茄后）
 *        └──────────────▶ 长休息 15 分钟 ──结束──▶ 新一轮（计数归零）
 * </pre>
 *
 * <p>计时器、剩余时间、阶段、轮次、今日番茄数全部放在这里，
 * Fragment 只负责“看”和“转发点击”。这样 Fragment 因为转屏、切换底部导航
 * 而销毁重建时，计时不会中断，进度也不会归零。</p>
 *
 * <p>使用 {@link SystemClock#elapsedRealtime()} 作为基准计算剩余时间，
 * 即使某几次回调被系统延迟，下一次 tick 也会自动纠正，不会越走越慢。</p>
 */
public class FocusViewModel extends ViewModel {

    private static final long TICK_INTERVAL = 200L;         // 刷新间隔

    private final MutableLiveData<Long> timeLeft =
            new MutableLiveData<>(PomodoroConfig.workMillis());
    private final MutableLiveData<Integer> progress = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> running = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> workMode = new MutableLiveData<>(true);
    private final MutableLiveData<Boolean> longBreak = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> currentRound = new MutableLiveData<>(1);
    private final MutableLiveData<Integer> todayCount = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> statusRes = new MutableLiveData<>(R.string.ready_to_start);
    private final MutableLiveData<Event<UiText>> message = new MutableLiveData<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final PomodoroRepository repository;
    private final FocusPhaseGateway phaseGateway;

    private long totalMillis = PomodoroConfig.workMillis(); // 当前阶段的完整时长
    private long leftMillis = PomodoroConfig.workMillis();  // 当前阶段剩余时长
    private long endAtElapsed = 0L;                         // 计时结束时刻（elapsedRealtime 基准）
    private long sessionStartWall = 0L;                     // 本轮开始的墙上时间，用于写记录

    /** 本轮循环里已经完成的工作番茄数，0～{@link PomodoroConfig#ROUNDS_PER_CYCLE} */
    private int completedRounds = 0;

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

    public FocusViewModel(PomodoroRepository repository, FocusPhaseGateway phaseGateway) {
        this.repository = repository;
        this.phaseGateway = phaseGateway;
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

    /** 当前休息是否为长休息（仅 workMode = false 时有意义） */
    public LiveData<Boolean> getLongBreak() {
        return longBreak;
    }

    /**
     * 当前阶段对应的轮次（1～{@link PomodoroConfig#ROUNDS_PER_CYCLE}）。
     * 工作阶段 = 正在进行的第几轮；休息阶段 = 刚完成的第几轮。
     */
    public LiveData<Integer> getCurrentRound() {
        return currentRound;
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
        statusRes.setValue(statusOfCurrentPhase());
        // 同时排一个系统闹钟：应用被切到后台、进程被冻结时 Handler 会停，
        // 但闹钟到点仍会拉起进程发通知 —— 这才是“离开页面也能知道”的保证。
        schedulePhaseEndAlarm();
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
        // 暂停：撤掉还没触发的阶段提醒，否则它会按原定时间误报
        phaseGateway.cancelPhaseEnd();
        // 暂停不写库：按产品决策（方案 B），暂停只是“停表”，只有主动重置才算中断。
        // 否则用户回一条消息就产生一条 interrupted 记录，统计会失真。
        // 开始时刻 sessionStartWall 保留，恢复时继续累计。
    }

    public void reset() {
        boolean started = sessionStartWall != 0L || leftMillis < totalMillis;
        handler.removeCallbacks(ticker);
        phaseGateway.cancelPhaseEnd();
        if (started) {
            saveInterruptedRecord();
        }
        running.setValue(false);
        workMode.setValue(true);
        longBreak.setValue(false);
        completedRounds = 0;
        currentRound.setValue(1);
        totalMillis = PomodoroConfig.workMillis();
        leftMillis = totalMillis;
        sessionStartWall = 0L;
        publish(totalMillis);
        statusRes.setValue(R.string.ready_to_start);
    }

    /** Fragment 每次回到前台都刷新一次今日完成数（可能被效率页改过数据） */
    public void refreshTodayCount() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        repository.loadTodayCount(today, todayCount::setValue);
    }

    /* ---------------- 内部逻辑 ---------------- */

    private int statusOfCurrentPhase() {
        if (Boolean.TRUE.equals(workMode.getValue())) {
            return R.string.focus_status_working;
        }
        return Boolean.TRUE.equals(longBreak.getValue())
                ? R.string.focus_status_long_break
                : R.string.focus_status_break;
    }

    /** 按当前阶段的剩余时长，排一个“阶段结束”的系统闹钟 */
    private void schedulePhaseEndAlarm() {
        boolean work = Boolean.TRUE.equals(workMode.getValue());
        boolean longBreakPhase = Boolean.TRUE.equals(longBreak.getValue());
        phaseGateway.schedulePhaseEnd(
                System.currentTimeMillis() + leftMillis, work, longBreakPhase);
    }

    private void publish(long left) {
        leftMillis = left;
        timeLeft.setValue(left);
        int percent = (int) ((totalMillis - left) * 100 / totalMillis);
        progress.setValue(Math.min(Math.max(percent, 0), 100));
    }

    /** 一个阶段走完（工作结束或休息结束） */
    private void finishSession() {
        handler.removeCallbacks(ticker);
        phaseGateway.cancelPhaseEnd();
        running.setValue(false);

        if (Boolean.TRUE.equals(workMode.getValue())) {
            finishWorkPhase();
        } else {
            finishBreakPhase();
        }
        sessionStartWall = 0L;
        publish(leftMillis);
    }

    /** 工作阶段结束：记一条完成记录 → 决定是短休息还是长休息 */
    private void finishWorkPhase() {
        saveCompletedRecord();
        Integer current = todayCount.getValue();
        todayCount.setValue((current == null ? 0 : current) + 1);

        completedRounds++;
        currentRound.setValue(completedRounds);
        workMode.setValue(false);

        boolean needLongBreak = completedRounds >= PomodoroConfig.ROUNDS_PER_CYCLE;
        longBreak.setValue(needLongBreak);
        totalMillis = needLongBreak
                ? PomodoroConfig.longBreakMillis()
                : PomodoroConfig.shortBreakMillis();
        leftMillis = totalMillis;
        statusRes.setValue(needLongBreak
                ? R.string.focus_status_long_break_done
                : R.string.focus_status_break_done);
    }

    /** 休息阶段结束：长休息后计数归零、开始新一轮；短休息则继续下一轮 */
    private void finishBreakPhase() {
        boolean wasLongBreak = Boolean.TRUE.equals(longBreak.getValue());
        if (wasLongBreak) {
            completedRounds = 0;
        }
        longBreak.setValue(false);
        workMode.setValue(true);
        currentRound.setValue(completedRounds + 1);

        totalMillis = PomodoroConfig.workMillis();
        leftMillis = totalMillis;
        statusRes.setValue(wasLongBreak
                ? R.string.focus_status_long_break_over
                : R.string.focus_status_ready_new);
    }

    private void saveCompletedRecord() {
        insertRecord(sessionStartWall, PomodoroConfig.workMillis(), PomodoroRecord.STATUS_COMPLETED);
    }

    private void saveInterruptedRecord() {
        if (sessionStartWall == 0L || leftMillis >= totalMillis) {
            return;
        }
        long duration = Math.max(totalMillis - leftMillis, 0L);
        insertRecord(sessionStartWall, duration, PomodoroRecord.STATUS_INTERRUPTED);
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

        PomodoroRecord record = new PomodoroRecord();
        record.setRecordDate(dateFormat.format(now));
        record.setStartTime(timeFormat.format(new Date(startWall)));
        record.setEndTime(timeFormat.format(now));
        record.setDuration(duration);
        record.setStatus(status);

        repository.insert(record, new PomodoroRepository.OnDone<Void>() {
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
