package com.example.helloworld_java.domain.reminder;

/**
 * 番茄钟“阶段结束”提醒的端口（接口）。
 *
 * <p>为什么要有这层接口：{@code FocusViewModel} 只应该知道
 * “到这个时刻提醒我”，不应该知道提醒是靠 {@code AlarmManager} 排的、
 * 还是靠前台服务算的。有了接口，ViewModel 就可以被替换实现（测试里塞假实现），
 * 这也是依赖倒置原则在实际项目里的用法。</p>
 */
public interface FocusPhaseGateway {

    /**
     * 排一个“阶段结束”的提醒。
     *
     * @param triggerAtWallMillis 结束时刻（System.currentTimeMillis 基准）
     * @param workPhase           true = 结束的是工作阶段（提醒去休息）
     *                            false = 结束的是休息阶段（提醒开始下一个番茄）
     * @param longBreak           仅当 workPhase = true 时有效：是否是长休息
     */
    void schedulePhaseEnd(long triggerAtWallMillis, boolean workPhase, boolean longBreak);

    /** 取消尚未触发的阶段结束提醒（暂停 / 重置 / 阶段已切换时调用） */
    void cancelPhaseEnd();
}
