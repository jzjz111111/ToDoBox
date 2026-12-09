package com.example.helloworld_java;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.helloworld_java.data.local.entity.TodoTask;

import org.junit.Test;

import java.util.Date;

/**
 * 列表刷新规则（TodoTask.equals）的单元测试。
 *
 * <p>这条规则决定 DiffUtil 会不会重画某一行，写错的表现是“数据变了界面没变”，
 * 用测试固定住最省心。</p>
 */
public class TodoTaskEqualsTest {

    private TodoTask newTask() {
        TodoTask task = new TodoTask("写周报", "周五前", new Date(1_700_000_000_000L), 2, "工作");
        task.setId(7);
        return task;
    }

    @Test
    public void 复制出来的对象内容相等() {
        TodoTask original = newTask();
        TodoTask copy = original.copy();

        assertTrue(original.equals(copy));
        assertEquals(original.hashCode(), copy.hashCode());
    }

    @Test
    public void 任一显示字段变化就不相等() {
        TodoTask original = newTask();

        TodoTask changed = original.copy();
        changed.setTitle("写周报（改）");
        assertFalse(original.equals(changed));

        TodoTask completed = original.copy();
        completed.setCompleted(true);
        assertFalse(original.equals(completed));

        TodoTask reminded = original.copy();
        reminded.setHasReminder(true);
        assertFalse(original.equals(reminded));
    }

    @Test
    public void id不参与内容比较() {
        TodoTask original = newTask();
        TodoTask another = original.copy();
        another.setId(99);

        // 身份由 DiffUtil 的 areItemsTheSame 负责，内容比较不看 id
        assertTrue(original.equals(another));
        assertNotEquals(0, original.hashCode());
    }
}
