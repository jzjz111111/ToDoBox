package com.example.helloworld_java.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.example.helloworld_java.data.local.dao.TodoTaskDao;
import com.example.helloworld_java.data.local.database.AppDatabase;
import com.example.helloworld_java.data.local.entity.TodoTask;

import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 待办数据仓库：整个 App 里访问待办数据的**唯一入口**。
 *
 * <p>它承担两件 UI 不该管的事：</p>
 * <ul>
 *   <li>线程：数据库读写全部丢到单线程池，调用方不用再写 Executor/Handler；</li>
 *   <li>抽象：上层只知道“我要数据/我要保存”，不知道数据存在 Room 里。</li>
 * </ul>
 *
 * <p>注意它**不做业务判断**（比如“完成了要不要取消闹钟”），
 * 那是 ViewModel 的职责，Repository 只负责“把数据搬进搬出”。</p>
 */
public class TodoRepository {

    private static final String TAG = "TodoRepository";

    private static volatile TodoRepository INSTANCE;

    private final TodoTaskDao todoTaskDao;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** 写操作完成后的回调，保证在主线程执行 */
    public interface OnDone<T> {
        void onDone(T result);

        /**
         * 失败回调。默认空实现，调用方不关心错误时可以不写。
         *
         * <p>为什么要有它：写操作（尤其是数据库）会失败，以前只在仓库里
         * {@code Log.e} 一下就结束了，界面以为成功，用户看到“保存了但列表没变”。
         * 现在失败必须有一条路径回到调用方。</p>
         */
        default void onError(Exception e) {
        }
    }

    private TodoRepository(Context context) {
        // 只用 application context，避免持有 Activity 造成内存泄漏
        todoTaskDao = AppDatabase.getInstance(context.getApplicationContext()).todoTaskDao();
    }

    public static TodoRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TodoRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new TodoRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    /* ---------------- 读 ---------------- */

    public LiveData<List<TodoTask>> getPendingTasks() {
        return todoTaskDao.observePendingTasks();
    }

    public LiveData<List<TodoTask>> getCompletedTasks() {
        return todoTaskDao.observeCompletedTasks();
    }

    /**
     * 同步查询单条任务。**只允许在非主线程调用**（例如 BroadcastReceiver 自己开的线程），
     * 在主线程调用会阻塞 UI。
     */
    public TodoTask getTaskByIdBlocking(int taskId) {
        return todoTaskDao.getTaskById(taskId);
    }

    /**
     * 同步查询所有未来的提醒。**只允许在非主线程调用**（开机重排闹钟时用）。
     */
    public List<TodoTask> getFutureRemindersBlocking(Date now) {
        return todoTaskDao.getFutureReminders(now);
    }

    /* ---------------- 写 ---------------- */

    public void insert(TodoTask task, OnDone<Long> callback) {
        ioExecutor.execute(() -> {
            try {
                long id = todoTaskDao.insert(task);
                if (callback != null) {
                    mainHandler.post(() -> callback.onDone(id));
                }
            } catch (Exception e) {
                Log.e(TAG, "插入待办失败", e);
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(e));
                }
            }
        });
    }

    public void update(TodoTask task, OnDone<Void> callback) {
        ioExecutor.execute(() -> {
            try {
                todoTaskDao.update(task);
                if (callback != null) {
                    mainHandler.post(() -> callback.onDone(null));
                }
            } catch (Exception e) {
                Log.e(TAG, "更新待办失败", e);
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(e));
                }
            }
        });
    }

    public void delete(TodoTask task, OnDone<Void> callback) {
        ioExecutor.execute(() -> {
            try {
                todoTaskDao.delete(task);
                if (callback != null) {
                    mainHandler.post(() -> callback.onDone(null));
                }
            } catch (Exception e) {
                Log.e(TAG, "删除待办失败", e);
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(e));
                }
            }
        });
    }
}
