package com.example.helloworld_java.app;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import java.util.function.Supplier;

/**
 * 手写的 ViewModel 工厂 —— 本项目“依赖注入”的最小形态。
 *
 * <p><b>为什么需要它</b>：{@code ViewModelProvider} 默认只能创建“无参构造”的 ViewModel。
 * 一旦 ViewModel 需要仓库、网关这类依赖，就必须告诉系统“怎么 new 它”。
 * 改造前所有 ViewModel 都继承 {@code AndroidViewModel}、在构造器里写
 * {@code TodoRepository.getInstance(application)} —— 依赖是<b>自己找来的</b>，
 * 不是<b>别人给的</b>，这有两个后果：</p>
 * <ul>
 *   <li>想换成假数据做单元测试，没有入口（构造器只要 Application）；</li>
 *   <li>依赖关系藏在实现里，看构造器看不出这个类到底需要什么。</li>
 * </ul>
 *
 * <p><b>改造后</b>：依赖从构造器进来，由 UI 层（组合根）决定传什么实现。
 * 测试时可以传一个假的仓库；线上传真实实现。</p>
 *
 * <p><b>为什么不用 Hilt</b>：Hilt 依赖注解处理器（kapt/KSP），本项目是纯 Java、
 * 没有 Kotlin 插件，为一个学习项目引入整套注解处理链成本过高。
 * 手写工厂能覆盖同样的“依赖从外部传入”的效果，且一眼能看懂。</p>
 *
 * <p>用法：{@code new ViewModelProvider(this, ViewModelFactory.of(() -> new XxxViewModel(repo)))}
 * —— 注意 factory 只在 ViewModel <b>第一次创建</b>时被调用；已经存在时直接返回旧实例，
 * lambda 不会执行。</p>
 */
public final class ViewModelFactory implements ViewModelProvider.Factory {

    private final Supplier<? extends ViewModel> creator;

    private ViewModelFactory(Supplier<? extends ViewModel> creator) {
        this.creator = creator;
    }

    public static ViewModelFactory of(Supplier<? extends ViewModel> creator) {
        return new ViewModelFactory(creator);
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        ViewModel viewModel = creator.get();
        if (!modelClass.isInstance(viewModel)) {
            // 类型对不上时尽早失败，比 ClassCastException 在别处爆炸好排查
            throw new IllegalArgumentException(
                    "工厂创建的是 " + viewModel.getClass().getName()
                            + "，但请求的是 " + modelClass.getName());
        }
        return (T) viewModel;
    }
}
