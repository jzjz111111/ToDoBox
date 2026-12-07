package com.example.helloworld_java.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.helloworld_java.data.local.entity.TodoTask;

import java.util.Date;
import java.util.List;

@Dao
public interface TodoTaskDao {
    @Insert
    long insert(TodoTask task);
    @Update
    void update(TodoTask task);
    @Query("SELECT * FROM todo_tasks WHERE id = :taskId LIMIT 1")
    TodoTask getTaskById(int taskId);
    @Query("SELECT * FROM todo_tasks WHERE is_completed = 0 ORDER BY " +
            "CASE priority WHEN 3 THEN 1 WHEN 2 THEN 2 WHEN 1 THEN 3 ELSE 4 END, due_date ASC")
    List<TodoTask> getPendingTasks();
    @Query("SELECT * FROM todo_tasks WHERE is_completed = 1 ORDER BY due_date DESC")
    List<TodoTask> getCompletedTasks();
    @Query("SELECT * FROM todo_tasks WHERE has_reminder = 1 AND reminder_time > :currentTime")
    List<TodoTask> getFutureReminders(Date currentTime);


}