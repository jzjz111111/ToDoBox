package com.example.helloworld_java.domain;

/**
 * 番茄钟的参数表（正规定义来自 Francesco Cirillo 的 Pomodoro Technique）：
 *
 * <ul>
 *   <li>一个番茄 = 25 分钟工作；</li>
 *   <li>每个番茄之间短休息 5 分钟；</li>
 *   <li>每完成 4 个番茄，长休息 15 分钟，然后开始新一轮循环。</li>
 * </ul>
 *
 * <p>为什么单独抽一个类：这些数字是<b>业务规则</b>，不是某个界面的常量。
 * 以前它们写死在 {@code FocusViewModel} 里，将来做「自定义时长」时
 * 要么改 ViewModel、要么到处复制。集中一处后，谁需要就直接读。</p>
 */
public final class PomodoroConfig {

    public static final int WORK_MINUTES = 25;
    public static final int SHORT_BREAK_MINUTES = 5;
    public static final int LONG_BREAK_MINUTES = 15;

    /** 完成多少个番茄进入一次长休息 */
    public static final int ROUNDS_PER_CYCLE = 4;

    private PomodoroConfig() {
    }

    public static long workMillis() {
        return WORK_MINUTES * 60_000L;
    }

    public static long shortBreakMillis() {
        return SHORT_BREAK_MINUTES * 60_000L;
    }

    public static long longBreakMillis() {
        return LONG_BREAK_MINUTES * 60_000L;
    }
}
