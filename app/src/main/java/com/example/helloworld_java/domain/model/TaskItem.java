package com.example.helloworld_java.domain.model;

import java.io.Serializable;
import java.util.Objects;

import java.util.Date;

/**
 * 待办任务的「领域模型」：业务层（ViewModel / 界面 / 提醒接口）眼中的一条任务。
 *
 * <p><b>它和 {@code TodoTask} 的区别</b>：</p>
 * <ul>
 *   <li>{@code data.local.entity.TodoTask} 是<b>存储模型</b>：它带 {@code @Entity}、
 *       {@code @PrimaryKey}、{@code @ColumnInfo}，描述的是“这张表长什么样”；</li>
 *   <li>本类是<b>领域模型</b>：一个普通 Java 对象，不认识 Room、不认识数据库，
 *       描述的是“一条任务有哪些业务字段”。</li>
 * </ul>
 *
 * <p><b>为什么要分成两个类</b>（多写一个类不是白费功夫）：</p>
 * <ol>
 *   <li><b>依赖方向</b>：业务代码 import 本类就够，不必 import 带 Room 注解的实体。
 *       以后换数据库（Room → SQLDelight / 网络接口），业务层一行不用改；</li>
 *   <li><b>可测试</b>：本类不依赖 Android，纯 JVM 单测直接 new；</li>
 *   <li><b>改动隔离</b>：数据库要加索引字段、要拆表、要改列名，只动实体和映射器，
 *       不会波及界面和 ViewModel。</li>
 * </ol>
 *
 * <p><b>两者的转换</b>只允许在 {@code data.mapper.TaskMapper} 里发生，
 * 而且只在数据层内部发生——这是“领域层不依赖数据层”的守门人。</p>
 *
 * <p>实现 {@link Serializable} 是因为它要作为编辑弹窗的 Bundle 参数、
 * Fragment Result 的返回值跨页面传递。</p>
 */
public class TaskItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String title;
    private String description;
    private Date dueDate;
    private Date reminderTime;
    private boolean completed;
    private int priority;
    private String category;
    private Date createTime;
    private boolean hasReminder;

    public TaskItem(String title, String description, Date dueDate, int priority, String category) {
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority;
        this.category = category;
        this.completed = false;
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

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public boolean isHasReminder() { return hasReminder; }
    public void setHasReminder(boolean hasReminder) { this.hasReminder = hasReminder; }

    /**
     * 复制一份。
     *
     * <p>DiffUtil 靠比较新旧两个对象判断“内容有没有变”。如果直接改列表里那个对象的字段，
     * 旧对象在比较前就已经变成新值，DiffUtil 会认为“没变化”，界面就不刷新。
     * 所以编辑/勾选前先复制，列表里的对象保持不动。</p>
     */
    public TaskItem copy() {
        TaskItem copy = new TaskItem(title, description, dueDate, priority, category);
        copy.setId(id);
        copy.setReminderTime(reminderTime);
        copy.setCompleted(completed);
        copy.setCreateTime(createTime);
        copy.setHasReminder(hasReminder);
        return copy;
    }

    /**
     * “内容是否相同”：只比较会影响界面显示的字段。
     *
     * <p>{@code id} 是身份（由 DiffUtil 的 areItemsTheSame 负责），
     * {@code createTime} 创建后不变，都不参与比较。</p>
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TaskItem)) {
            return false;
        }
        TaskItem other = (TaskItem) o;
        return completed == other.completed
                && hasReminder == other.hasReminder
                && priority == other.priority
                && Objects.equals(title, other.title)
                && Objects.equals(description, other.description)
                && Objects.equals(category, other.category)
                && Objects.equals(dueDate, other.dueDate)
                && Objects.equals(reminderTime, other.reminderTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, description, dueDate, reminderTime,
                completed, priority, category, hasReminder);
    }
}
