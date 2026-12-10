package com.example.helloworld_java;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.data.mapper.TaskMapper;
import com.example.helloworld_java.domain.model.TaskItem;

import org.junit.Test;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * {@link TaskMapper} 的单元测试。
 *
 * <p><b>为什么这层最需要测试</b>：实体和领域模型是两个独立的类，字段靠手写代码一一对应。
 * 以后给任务加一个字段（比如“标签”），只改了实体忘了改 Mapper，
 * 结果就是“数据库里有值、界面永远显示不出来”，而且不会报任何错。
 * 往返测试能立刻抓到这种漏字段。</p>
 *
 * <p>这组测试能在纯 JVM 上跑，正是把 Room 实体挡在业务层之外的收益之一。</p>
 */
public class TaskMapperTest {

    private TodoTask newEntity() {
        TodoTask entity = new TodoTask("写周报", "周五前发给组长",
                new Date(1_700_000_000_000L), 3, "工作");
        entity.setId(42);
        entity.setReminderTime(new Date(1_700_100_000_000L));
        entity.setCompleted(true);
        entity.setHasReminder(true);
        entity.setCreateTime(new Date(1_699_000_000_000L));
        return entity;
    }

    @Test
    public void toItem_keepsEveryField() {
        TodoTask entity = newEntity();

        TaskItem item = TaskMapper.toItem(entity);

        assertEquals(42, item.getId());
        assertEquals("写周报", item.getTitle());
        assertEquals("周五前发给组长", item.getDescription());
        assertEquals(3, item.getPriority());
        assertEquals("工作", item.getCategory());
        assertTrue(item.isCompleted());
        assertTrue(item.isHasReminder());
        assertEquals(entity.getDueDate(), item.getDueDate());
        assertEquals(entity.getReminderTime(), item.getReminderTime());
        assertEquals(entity.getCreateTime(), item.getCreateTime());
    }

    @Test
    public void roundTrip_returnsEquivalentEntity() {
        TodoTask original = newEntity();

        TodoTask back = TaskMapper.toEntity(TaskMapper.toItem(original));

        assertEquals(original.getId(), back.getId());
        assertEquals(original.getTitle(), back.getTitle());
        assertEquals(original.getDescription(), back.getDescription());
        assertEquals(original.getPriority(), back.getPriority());
        assertEquals(original.getCategory(), back.getCategory());
        assertEquals(original.isCompleted(), back.isCompleted());
        assertEquals(original.isHasReminder(), back.isHasReminder());
        assertEquals(original.getDueDate(), back.getDueDate());
        assertEquals(original.getReminderTime(), back.getReminderTime());
        assertEquals(original.getCreateTime(), back.getCreateTime());
    }

    @Test
    public void nullAndEmpty_areSafe() {
        assertNull(TaskMapper.toItem(null));
        assertNull(TaskMapper.toEntity(null));
        assertTrue(TaskMapper.toItems(null).isEmpty());
        assertTrue(TaskMapper.toItems(Arrays.asList()).isEmpty());
    }

    @Test
    public void toItems_mapsListInOrder() {
        TodoTask first = newEntity();
        TodoTask second = newEntity();
        second.setId(43);
        second.setTitle("买牛奶");

        List<TodoTask> entities = Arrays.asList(first, second);
        List<TaskItem> items = TaskMapper.toItems(entities);

        assertEquals(2, items.size());
        assertEquals(42, items.get(0).getId());
        assertEquals(43, items.get(1).getId());
        assertEquals("买牛奶", items.get(1).getTitle());
    }
}
