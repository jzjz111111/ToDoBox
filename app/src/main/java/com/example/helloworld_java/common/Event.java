package com.example.helloworld_java.common;

/**
 * 一次性事件包装类。
 *
 * <p>问题背景：{@code LiveData} 是“状态”，不是“事件”。只要观察者重新注册
 * （例如切到别的 Tab 再切回来，Fragment 的 View 重建），它就会立刻收到
 * LiveData 里**最后一次的值**。如果这个值是“请弹一个 Toast”，用户就会看到
 * 同一个 Toast 反复弹出。
 *
 * <p>解决办法：把值包在 {@code Event} 里，观察者只能用
 * {@link #getContentIfNotHandled()} 取一次，取过之后 {@code handled} 变成 true，
 * 之后再取值返回 {@code null}，于是“弹一次就没了”。
 *
 * @param <T> 事件内容类型
 */
public class Event<T> {

    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    /**
     * 只在“尚未被消费”时返回内容，并把事件标记为已消费。
     *
     * @return 首次调用返回事件内容，之后返回 {@code null}
     */
    public T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }

    /** 偷看内容但不消费，通常只用于调试 */
    public T peek() {
        return content;
    }
}
