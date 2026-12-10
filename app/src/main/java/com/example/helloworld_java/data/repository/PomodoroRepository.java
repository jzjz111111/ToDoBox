package com.example.helloworld_java.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.example.helloworld_java.data.local.dao.PomodoroRecordDao;
import com.example.helloworld_java.data.local.database.AppDatabase;
import com.example.helloworld_java.data.local.entity.PomodoroRecord;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 番茄记录的仓库：专注页写记录、查今日次数都走这里。
 *
 * <p>和 {@link RoomTaskRepository} 同构：单例 + 单线程池 + 主线程回调，
 * 上层不再关心数据存哪、在哪个线程跑。</p>
 */
public class PomodoroRepository {

    private static final String TAG = "PomodoroRepository";

    private static volatile PomodoroRepository INSTANCE;

    private final PomodoroRecordDao pomodoroRecordDao;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnDone<T> {
        void onDone(T result);

        /** 失败回调，默认空实现；关心错误的调用方覆盖它 */
        default void onError(Exception e) {
        }
    }

    private PomodoroRepository(Context context) {
        pomodoroRecordDao = AppDatabase.getInstance(context.getApplicationContext()).pomodoroRecordDao();
    }

    public static PomodoroRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (PomodoroRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new PomodoroRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    /** 写一条记录；callback 可为 null（专注页写完不需要额外动作） */
    public void insert(PomodoroRecord record, OnDone<Void> callback) {
        ioExecutor.execute(() -> {
            try {
                pomodoroRecordDao.insert(record);
                if (callback != null) {
                    mainHandler.post(() -> callback.onDone(null));
                }
            } catch (Exception e) {
                Log.e(TAG, "保存番茄记录失败", e);
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(e));
                }
            }
        });
    }

    /** 查某天已完成的番茄数，回调在主线程 */
    public void loadTodayCount(String date, OnDone<Integer> callback) {
        ioExecutor.execute(() -> {
            try {
                int count = pomodoroRecordDao.getTodayCountSync(date);
                if (callback != null) {
                    mainHandler.post(() -> callback.onDone(count));
                }
            } catch (Exception e) {
                Log.e(TAG, "读取今日番茄数失败", e);
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(e));
                }
            }
        });
    }

    /* ---------------- 效率页统计（都是会自己更新的 LiveData） ---------------- */

    public LiveData<List<PomodoroRecord>> getRecordsByDate(String date) {
        return pomodoroRecordDao.getRecordsByDate(date);
    }

    public LiveData<Integer> getCompletedCountByDate(String date) {
        return pomodoroRecordDao.getCompletedCountByDate(date);
    }

    public LiveData<Integer> getTotalCompletedCount() {
        return pomodoroRecordDao.getTotalCompletedCount();
    }

    public LiveData<Long> getTotalDurationByDate(String date) {
        return pomodoroRecordDao.getTotalDurationByDate(date);
    }

    public LiveData<Long> getTotalDuration() {
        return pomodoroRecordDao.getTotalDuration();
    }

    public LiveData<Integer> getStreakDays() {
        return pomodoroRecordDao.getStreakDays();
    }

    public LiveData<PomodoroRecordDao.BestDayRecord> getBestDayRecord() {
        return pomodoroRecordDao.getBestDayRecord();
    }

    /**
     * 日均时长 = 总时长 / 有记录的天数（无记录时按 1 天算，避免除零）。
     * 两个同步查询必须放在同一个后台任务里完成，结果回主线程。
     */
    public void loadAverageDailyDuration(OnDone<Long> callback) {
        ioExecutor.execute(() -> {
            long average = 0L;
            try {
                Long totalDuration = pomodoroRecordDao.getTotalDurationSync();
                Integer days = pomodoroRecordDao.getDistinctRecordDaysSync();
                long totalMs = totalDuration == null ? 0L : totalDuration;
                int dayCount = (days == null || days == 0) ? 1 : days;
                average = totalMs / dayCount;
            } catch (Exception e) {
                Log.e(TAG, "日均时长计算失败", e);
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(e));
                }
                return;
            }
            if (callback != null) {
                long result = average;
                mainHandler.post(() -> callback.onDone(result));
            }
        });
    }
}
