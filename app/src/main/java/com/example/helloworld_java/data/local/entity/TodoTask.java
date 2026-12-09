package com.example.helloworld_java.data.local.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.io.Serializable;
import java.util.Date;

@Entity(tableName = "todo_tasks")
public class TodoTask implements Serializable {

    /**
     * 序列化版本号：Bundle / Intent 传递对象时用它判断“存进去的类和现在的类是不是同一个版本”。
     * 只在实体结构发生不兼容变化时才需要改它。
     */
    private static final long serialVersionUID = 1L;

    @PrimaryKey(autoGenerate = true)
    private int id;
    @ColumnInfo(name = "title")
    private String title;
    @ColumnInfo(name = "description")
    private String description;
    @ColumnInfo(name = "due_date")
    private Date dueDate;
    @ColumnInfo(name = "reminder_time")
    private Date reminderTime;
    @ColumnInfo(name ="is_completed")
    private boolean isCompleted;
    @ColumnInfo(name = "priority")
    private int priority;
    @ColumnInfo(name = "category")
    private String category;
    @ColumnInfo(name = "create_time")
    private Date createTime;
    @ColumnInfo(name = "has_reminder")
    private boolean hasReminder;

    public TodoTask(String title, String description, Date dueDate, int priority, String category) {
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority;
        this.category = category;
        this.isCompleted = false;
        this.createTime = new Date();
        this.hasReminder = false;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Date getDueDate() { return dueDate; }
    public void setDueDate(Date dueDate) { this.dueDate = dueDate; }

    public Date getReminderTime() { return reminderTime; }
    public void setReminderTime(Date reminderTime) { this.reminderTime = reminderTime; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public boolean isHasReminder() { return hasReminder; }
    public void setHasReminder(boolean hasReminder) { this.hasReminder = hasReminder; }

    /**
     * 复制一份任务对象。
     *
     * <p>为什么要复制：DiffUtil 判断「内容有没有变」靠的是比较新旧两个对象。
     * 如果直接改列表里那个对象的字段（in-place 修改），旧对象在被比较前就已经变成新值了，
     * DiffUtil 会认为“没变化”，界面就不会刷新。所以编辑/勾选前先复制，
     * 列表里的对象保持不动，交给数据库返回新对象。</p>
     */
    public TodoTask copy() {
        TodoTask copy = new TodoTask(title, description, dueDate, priority, category);
        copy.setId(id);
        copy.setReminderTime(reminderTime);
        copy.setCompleted(isCompleted);
        copy.setCreateTime(createTime);
        copy.setHasReminder(hasReminder);
        return copy;
    }

    /**
     * “内容是否相同”：只比较会影响界面显示的字段。
     *
     * <p>为什么要有这个方法：以前判断“内容变了没有”这件事写在
     * {@code TodoAdapter} 的 {@code areContentsTheSame} 里，是一长串手写比较。
     * 一旦实体新增字段（比如这次的 {@code hasReminder}），很容易只加字段忘了加比较，
     * 结果就是“数据变了、界面不刷新”。现在比较规则跟着实体走，
     * 加字段时 IDE 和测试都能在同一处发现遗漏。</p>
     *
     * <p>不参与比较的字段：{@code id} 是“身份”，由 DiffUtil 的
     * {@code areItemsTheSame} 负责；{@code createTime} 创建后永不变化。</p>
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TodoTask)) {
            return false;
        }
        TodoTask other = (TodoTask) o;
        return isCompleted == other.isCompleted
                && hasReminder == other.hasReminder
                && priority == other.priority
                && java.util.Objects.equals(title, other.title)
                && java.util.Objects.equals(description, other.description)
                && java.util.Objects.equals(category, other.category)
                && java.util.Objects.equals(dueDate, other.dueDate)
                && java.util.Objects.equals(reminderTime, other.reminderTime);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(title, description, dueDate, reminderTime,
                isCompleted, priority, category, hasReminder);
    }
}