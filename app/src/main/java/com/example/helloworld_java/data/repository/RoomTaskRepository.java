package com.example.helloworld_java.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.helloworld_java.data.local.dao.TodoTaskDao;
import com.example.helloworld_java.data.local.database.AppDatabase;
import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.data.mapper.TaskMapper;
import com.example.helloworld_java.domain.model.TaskItem;
import com.example.helloworld_java.domain.repository.TaskRepository;

import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * {@link TaskRepository} 的 Room 实现：把领域层的请求翻译成对 Room 的读写。
 *
 * <p><b>这个类的职责边界</b>：</p>
 * <ul>
 *   <li>线程：所有数据库读写丢到单线程池，回调切回主线程；</li>
 *   <li>映射：进出都过 {@link TaskMapper}，上层永远拿不到 {@link TodoTask}；</li>
 *   <li>单例：整个 App 共用一个实例（同一个线程池、同一份日志 TAG）。</li>
 * </ul>
 *
 * <p><b>它不做业务判断</b>（比如“完成了要不要取消闹钟”），那是 ViewModel 的事。
 * 仓库只负责“把数据搬进搬出”，这条边界一旦破了，业务就会散落在数据层，
 * 换个界面就得抄一遍。</p>
 */
public class RoomTaskRepository implements TaskRepository {

    private static final String TAG = "RoomTaskRepository";

    private static volatile RoomTaskRepository INSTANCE;

    private final TodoTaskDao todoTaskDao;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private RoomTaskRepository(Context context) {
        // 只用 application context，避免持有 Activity 造成内存泄漏
        todoTaskDao = AppDatabase.getInstance(context.getApplicationContext()).todoTaskDao();
    }

    public static RoomTaskRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (RoomTaskRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new RoomTaskRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    /* ---------------- 读 ---------------- */

    /**
     * Room 返回的是 {@code LiveData<List<TodoTask>>}，这里用
     * {@link Transformations#map} 转成领域模型列表。
     *
     * <p>为什么用 map 而不是自己写 Observer：map 会生成一个新的 LiveData，
     * 源数据变化时自动重算、自动切换，转换函数在主线程执行；
     * 要转的只是一个小列表，开销可以忽略。</p>
     */
    @Override
    public LiveData<List<TaskItem>> getPendingTasks() {
        return Transformations.map(todoTaskDao.observePendingTasks(), TaskMapper::toItems);
    }

    @Override
    public LiveData<List<TaskItem>> getCompletedTasks() {
        return Transformations.map(todoTaskDao.observeCompletedTasks(), TaskMapper::toItems);
    }

    @Override
    public TaskItem getTaskByIdBlocking(int taskId) {
        return TaskMapper.toItem(todoTaskDao.getTaskById(taskId));
    }

    @Override
    public List<TaskItem> getFutureRemindersBlocking(Date now) {
        return TaskMapper.toItems(todoTaskDao.getFutureReminders(now));
    }

    /* ---------------- 写 ---------------- */

    @Override
    public void insert(TaskItem task, OnDone<Long> callback) {
        ioExecutor.execute(() -> {
            try {
                long id = todoTaskDao.insert(TaskMapper.toEntity(task));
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

    @Override
    public void update(TaskItem task, OnDone<Void> callback) {
        ioExecutor.execute(() -> {
            try {
                todoTaskDao.update(TaskMapper.toEntity(task));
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

    @Override
    public void delete(TaskItem task, OnDone<Void> callback) {
        ioExecutor.execute(() -> {
            try {
                todoTaskDao.delete(TaskMapper.toEntity(task));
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
