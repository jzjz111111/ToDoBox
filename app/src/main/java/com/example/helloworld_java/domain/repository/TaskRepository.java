package com.example.helloworld_java.domain.repository;

import androidx.lifecycle.LiveData;

import com.example.helloworld_java.domain.model.TaskItem;

import java.util.Date;
import java.util.List;

/**
 * 待办数据的「端口」：业务层访问任务数据的唯一方式。
 *
 * <p><b>和改造前的差别</b>：以前 {@code HomeViewModel} 的字段类型是
 * {@code data.repository.TodoRepository}——一个<b>具体类</b>。具体类意味着：</p>
 * <ul>
 *   <li>ViewModel 知道数据存在 Room 里（看 import 就知道）；</li>
 *   <li>单测想造“数据库里有两条任务”的场景，只能真的去启动 Room，
 *       在纯 JVM 测试里做不到，只能跑真机/模拟器；</li>
 *   <li>以后换数据源（加云同步、加本地缓存），要改 ViewModel 的构造器和 import。</li>
 * </ul>
 *
 * <p><b>现在</b>：ViewModel 只依赖本接口，方法参数和返回值全是领域模型
 * {@link TaskItem}，看不到 Room 的影子；测试时传一个手写的假实现即可。</p>
 *
 * <p>实现类在数据层：{@code data.repository.RoomTaskRepository}。
 * 这种“接口在上层、实现在下层、依赖倒着指”的结构就是<b>依赖倒置</b>：
 * 上层不 import 下层，下层来满足上层定义的契约。</p>
 *
 * <p><b>一个必须承认的妥协</b>：接口里用了 {@link LiveData}，而 LiveData 来自
 * AndroidX（Android 库）。严格意义上领域层应该完全无 Android 依赖；
 * 换成纯 Java 的 {@code Flow}/{@code Observable} 需要引入 Kotlin 协程或 RxJava，
 * 对这个教学项目成本过高。所以这里选择“LiveData 可以接受，Room 绝对不行”。</p>
 */
public interface TaskRepository {

    /** 写操作完成后的回调。保证在主线程执行，可以直接改界面。 */
    interface OnDone<T> {
        void onDone(T result);

        /**
         * 失败回调。默认空实现，调用方不关心错误时可以不写。
         *
         * <p>为什么要有它：数据库写失败不能只在仓库里 Log 一下就结束，
         * 否则界面以为保存成功，用户看到“保存了但列表没变”。</p>
         */
        default void onError(Exception e) {
        }
    }

    /* ---------------- 读 ---------------- */

    /** 未完成的任务，按优先级、截止日期排序；数据变化时自动推送 */
    LiveData<List<TaskItem>> getPendingTasks();

    /** 已完成的任务，按截止日期倒序 */
    LiveData<List<TaskItem>> getCompletedTasks();

    /** 同步查一条，**只允许非主线程调用**（通知接收器里用） */
    TaskItem getTaskByIdBlocking(int taskId);

    /** 同步查所有未来的提醒，**只允许非主线程调用**（开机重排闹钟时用） */
    List<TaskItem> getFutureRemindersBlocking(Date now);

    /* ---------------- 写 ---------------- */

    /** 新增；回调里带回数据库生成的自增 id */
    void insert(TaskItem task, OnDone<Long> callback);

    /** 整行更新 */
    void update(TaskItem task, OnDone<Void> callback);

    /** 按主键删除 */
    void delete(TaskItem task, OnDone<Void> callback);
}
