package com.example.helloworld_java.data.mapper;

import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.domain.model.TaskItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 存储模型（{@link TodoTask}）与领域模型（{@link TaskItem}）之间的转换器。
 *
 * <p><b>为什么单独建一个类</b>：如果让实体自己写 {@code toItem()}、让领域模型写
 * {@code toEntity()}，两个类就会互相 import——领域模型反过来依赖了 Room 注解，
 * 分层就白做了。把“两边都认识”的知识集中在一个类里，依赖方向永远指向内部：</p>
 *
 * <pre>
 *   data.local.entity ──依赖──▶ data.mapper ──依赖──▶ domain.model
 *                                   ▲
 *                              data.repository 调用它
 * </pre>
 *
 * <p><b>为什么全是 static 方法</b>：没有任何状态，不需要 new 一个对象出来。</p>
 *
 * <p><b>改字段时的纪律</b>：实体加一个字段，这里必须同步加一行映射，
 * 否则该字段一过层就丢。这是这层设计唯一的新增维护点，必须接受。</p>
 */
public final class TaskMapper {

    private TaskMapper() {
        // 工具类，不允许 new
    }

    /** 存储模型 → 领域模型 */
    public static TaskItem toItem(TodoTask entity) {
        if (entity == null) {
            return null;
        }
        TaskItem item = new TaskItem(
                entity.getTitle(),
                entity.getDescription(),
                entity.getDueDate(),
                entity.getPriority(),
                entity.getCategory());
        item.setId(entity.getId());
        item.setReminderTime(entity.getReminderTime());
        item.setCompleted(entity.isCompleted());
        item.setCreateTime(entity.getCreateTime());
        item.setHasReminder(entity.isHasReminder());
        return item;
    }

    /** 领域模型 → 存储模型 */
    public static TodoTask toEntity(TaskItem item) {
        if (item == null) {
            return null;
        }
        TodoTask entity = new TodoTask(
                item.getTitle(),
                item.getDescription(),
                item.getDueDate(),
                item.getPriority(),
                item.getCategory());
        entity.setId(item.getId());
        entity.setReminderTime(item.getReminderTime());
        entity.setCompleted(item.isCompleted());
        entity.setCreateTime(item.getCreateTime());
        entity.setHasReminder(item.isHasReminder());
        return entity;
    }

    /** 批量转换（列表可能为 null，DAO 在极端情况下会返回 null） */
    public static List<TaskItem> toItems(List<TodoTask> entities) {
        if (entities == null) {
            return Collections.emptyList();
        }
        List<TaskItem> items = new ArrayList<>(entities.size());
        for (TodoTask entity : entities) {
            items.add(toItem(entity));
        }
        return items;
    }
}
