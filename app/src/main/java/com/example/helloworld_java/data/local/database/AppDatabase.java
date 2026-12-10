package com.example.helloworld_java.data.local.database;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import android.content.Context;

import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.data.local.entity.PomodoroRecord;
import com.example.helloworld_java.data.converter.RoomConverters;
import com.example.helloworld_java.data.local.dao.TodoTaskDao;
import com.example.helloworld_java.data.local.dao.PomodoroRecordDao;

/**
 * 应用的 Room 数据库。
 *
 * <p><b>版本与迁移规则（很重要，改表结构前先读）：</b></p>
 * <ol>
 *   <li>实体字段一改（增删列、改类型、改列名），{@code version} 必须 +1；</li>
 *   <li>同时在 {@code databaseBuilder(...).addMigrations(...)} 里补一条
 *       {@code Migration(旧版本, 新版本)}，写清楚 ALTER / CREATE 语句；</li>
 *   <li><b>不要</b>用 {@code fallbackToDestructiveMigration()}：它会在版本号变化时
 *       直接删掉整张表重建，用户的历史待办和番茄记录会无声消失。</li>
 * </ol>
 *
 * <p>当前 {@code version = 5} 且是从第一版就存在的版本号，没有更老的库需要迁移。
 * 如果以后升到 6 却没有写 Migration(5, 6)，Room 会在启动时抛
 * {@code IllegalStateException: A migration from 5 to 6 was required but not found}——
 * 这是“立刻报错”，比悄悄清库安全得多。</p>
 */
@Database(entities = {TodoTask.class, PomodoroRecord.class}, version = 5, exportSchema = false)
@TypeConverters({RoomConverters.class})
public abstract class AppDatabase extends RoomDatabase {
    public abstract TodoTaskDao todoTaskDao();
    public abstract PomodoroRecordDao pomodoroRecordDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "todo_database")
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}