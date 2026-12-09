package com.example.helloworld_java.feature.home;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.helloworld_java.common.Event;
import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.data.repository.TodoRepository;
import com.example.helloworld_java.reminder.NotificationHelper;
import com.example.helloworld_java.reminder.ReminderScheduler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 待办页的“大脑”。
 *
 * <p>UI 只从这里拿一个 {@link UiState}，里面已经算好：要显示的列表、两个计数。
 * Fragment 不再自己拼列表、不再自己数条数。</p>
 *
 * <p>业务规则也在这里：新增还是更新（看 id）、完成/取消完成后闹钟怎么处理。</p>
 */
public class HomeViewModel extends AndroidViewModel {

    /** 一次性的界面状态：列表 + 两个计数，避免 UI 层东拼西凑 */
    public static class UiState {
        public final List<TodoTask> tasks;
        public final int pendingCount;
        public final int completedCount;

        UiState(List<TodoTask> tasks, int pendingCount, int completedCount) {
            this.tasks = tasks;
            this.pendingCount = pendingCount;
            this.completedCount = completedCount;
        }

        public boolean isEmpty() {
            return tasks.isEmpty();
        }
    }

    private final TodoRepository repository;
    private final MediatorLiveData<UiState> uiState = new MediatorLiveData<>();

    /** 一次性事件：任务已存好，但系统不允许精确闹钟，需要引导用户去授权 */
    private final MutableLiveData<Event<Boolean>> exactAlarmPermissionEvent = new MutableLiveData<>();

    /** 一次性事件：写操作失败时给用户的提示 */
    private final MutableLiveData<Event<String>> message = new MutableLiveData<>();

    private List<TodoTask> pendingTasks = Collections.emptyList();
    private List<TodoTask> completedTasks = Collections.emptyList();

    public HomeViewModel(@NonNull Application application) {
        super(application);
        repository = TodoRepository.getInstance(application);

        // 两个数据源合并成一个 UI 状态：任何一个变了就重算
        uiState.addSource(repository.getPendingTasks(), list -> {
            pendingTasks = list == null ? Collections.emptyList() : list;
            publishState();
        });
        uiState.addSource(repository.getCompletedTasks(), list -> {
            completedTasks = list == null ? Collections.emptyList() : list;
            publishState();
        });
    }

    public LiveData<UiState> getUiState() {
        return uiState;
    }

    /** 观察它：拿到 true 表示“该提示用户去开启精确闹钟权限了” */
    public LiveData<Event<Boolean>> getExactAlarmPermissionEvent() {
        return exactAlarmPermissionEvent;
    }

    /** 观察它：写库失败时的提示文本 */
    public LiveData<Event<String>> getMessage() {
        return message;
    }

    /**
     * 保存任务：id == 0 视为新增，否则是编辑。
     * 新增要等数据库回填自增 id 之后再排闹钟，否则所有新任务会用 id=0 互相覆盖。
     */
    public void saveTask(TodoTask task) {
        if (task.getId() == 0) {
            repository.insert(task, new TodoRepository.OnDone<Long>() {
                @Override
                public void onDone(Long id) {
                    task.setId(id.intValue());
                    onTaskPersisted(task);
                }

                @Override
                public void onError(Exception e) {
                    message.setValue(new Event<>("保存失败，请重试"));
                }
            });
        } else {
            repository.update(task, new TodoRepository.OnDone<Void>() {
                @Override
                public void onDone(Void ignored) {
                    onTaskPersisted(task);
                }

                @Override
                public void onError(Exception e) {
                    message.setValue(new Event<>("保存失败，请重试"));
                }
            });
        }
    }

    /** 数据已经落库之后才做的事：排闹钟 + 判断要不要提示授权 */
    private void onTaskPersisted(TodoTask task) {
        rescheduleReminder(task);

        boolean hasFutureReminder = !task.isCompleted()
                && task.getReminderTime() != null
                && task.getReminderTime().after(new Date());
        if (hasFutureReminder && !ReminderScheduler.canScheduleExact(getApplication())) {
            exactAlarmPermissionEvent.setValue(new Event<>(true));
        }
    }

    /** 勾选/取消勾选完成 */
    public void setCompleted(TodoTask task, boolean completed) {
        // 同样用副本，避免直接改动列表里的对象导致 DiffUtil 判断“没变化”
        TodoTask updated = task.copy();
        updated.setCompleted(completed);
        saveTask(updated);
    }

    /** 删除任务：删库成功后再取消它可能存在的闹钟与通知 */
    public void deleteTask(TodoTask task) {
        repository.delete(task, new TodoRepository.OnDone<Void>() {
            @Override
            public void onDone(Void ignored) {
                ReminderScheduler.cancel(getApplication(), task.getId());
                NotificationHelper.cancelShownNotification(getApplication(), task.getId());
            }

            @Override
            public void onError(Exception e) {
                message.setValue(new Event<>("删除失败，请重试"));
            }
        });
    }

    /**
     * 撤销删除：带着原 id 插回去（Room 的 autoGenerate 在主键非 0 时会直接使用该值），
     * 这样列表位置、闹钟的 requestCode 都和删除前一致。
     */
    public void restoreTask(TodoTask task) {
        repository.insert(task, new TodoRepository.OnDone<Long>() {
            @Override
            public void onDone(Long id) {
                task.setId(id.intValue());
                onTaskPersisted(task);
            }

            @Override
            public void onError(Exception e) {
                message.setValue(new Event<>("撤销失败，请重试"));
            }
        });
    }

    /**
     * 任务变了之后，闹钟要不要跟着变：
     * 已完成 / 没有提醒时间 / 提醒时间已经过去 → 取消；否则重新排。
     */
    private void rescheduleReminder(TodoTask task) {
        Context context = getApplication();
        boolean shouldCancel = task.isCompleted()
                || task.getReminderTime() == null
                || !task.getReminderTime().after(new Date());
        if (shouldCancel) {
            ReminderScheduler.cancel(context, task.getId());
        } else {
            ReminderScheduler.schedule(context, task);
        }
    }

    private void publishState() {
        List<TodoTask> all = new ArrayList<>(pendingTasks.size() + completedTasks.size());
        all.addAll(pendingTasks);
        all.addAll(completedTasks);
        uiState.setValue(new UiState(all, pendingTasks.size(), completedTasks.size()));
    }
}
