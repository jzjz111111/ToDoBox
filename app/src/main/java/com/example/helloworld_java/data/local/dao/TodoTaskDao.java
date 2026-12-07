package com.example.helloworld_java.data.local.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.lifecycle.LiveData;

import com.example.helloworld_java.data.local.entity.TodoTask;

import java.util.Date;
import java.util.List;

@Dao
public interface TodoTaskDao {
    @Insert
    long insert(TodoTask task);
    @Update
    void update(TodoTask task);

    /** 按主键删除一行；恢复时用 @Insert 带原 id 插回即可 */
    @Delete
    void delete(TodoTask task);
    @Query("SELECT * FROM todo_tasks WHERE id = :taskId LIMIT 1")
    TodoTask getTaskById(int taskId);

    /**
     * 观察者版本：表里任何一行发生变化，Room 会自动重新执行这条查询，
     * 并把新结果推给 LiveData 的订阅者。UI 不再需要“手动刷新”。
     */
    @Query("SELECT * FROM todo_tasks WHERE is_completed = 0 ORDER BY " +
            "CASE priority WHEN 3 THEN 1 WHEN 2 THEN 2 WHEN 1 THEN 3 ELSE 4 END, due_date ASC")
    LiveData<List<TodoTask>> observePendingTasks();

    @Query("SELECT * FROM todo_tasks WHERE is_completed = 1 ORDER BY due_date DESC")
    LiveData<List<TodoTask>> observeCompletedTasks();

    @Query("SELECT * FROM todo_tasks WHERE has_reminder = 1 AND reminder_time > :currentTime")
    List<TodoTask> getFutureReminders(Date currentTime);


}