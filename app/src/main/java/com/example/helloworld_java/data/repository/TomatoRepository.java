package com.example.helloworld_java.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.helloworld_java.data.local.dao.TomatoRecordDao;
import com.example.helloworld_java.data.local.database.AppDatabase;
import com.example.helloworld_java.data.local.entity.TomatoRecord;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 番茄记录的仓库：专注页写记录、查今日次数都走这里。
 *
 * <p>和 {@link TodoRepository} 同构：单例 + 单线程池 + 主线程回调，
 * 上层不再关心数据存哪、在哪个线程跑。</p>
 */
public class TomatoRepository {

    private static final String TAG = "TomatoRepository";

    private static volatile TomatoRepository INSTANCE;

    private final TomatoRecordDao tomatoRecordDao;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnDone<T> {
        void onDone(T result);
    }

    private TomatoRepository(Context context) {
        tomatoRecordDao = AppDatabase.getInstance(context.getApplicationContext()).tomatoRecordDao();
    }

    public static TomatoRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TomatoRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new TomatoRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    /** 写一条记录；callback 可为 null（专注页写完不需要额外动作） */
    public void insert(TomatoRecord record, OnDone<Void> callback) {
        ioExecutor.execute(() -> {
            try {
                tomatoRecordDao.insert(record);
                if (callback != null) {
                    mainHandler.post(() -> callback.onDone(null));
                }
            } catch (Exception e) {
                Log.e(TAG, "保存番茄记录失败", e);
            }
        });
    }

    /** 查某天已完成的番茄数，回调在主线程 */
    public void loadTodayCount(String date, OnDone<Integer> callback) {
        ioExecutor.execute(() -> {
            try {
                int count = tomatoRecordDao.getTodayCountSync(date);
                if (callback != null) {
                    mainHandler.post(() -> callback.onDone(count));
                }
            } catch (Exception e) {
                Log.e(TAG, "读取今日番茄数失败", e);
            }
        });
    }
}
