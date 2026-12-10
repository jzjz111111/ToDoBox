package com.example.helloworld_java;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import androidx.lifecycle.ViewModel;

import com.example.helloworld_java.app.ViewModelFactory;

import org.junit.Test;

/**
 * 验证手写工厂的两个行为：正常创建、类型不匹配时尽早报错。
 *
 * <p>这组测试能跑起来本身就是改造的成果 —— 以前 ViewModel 只能由
 * {@code AndroidViewModel(Application)} 创建，在 JVM 上根本拿不到 Application，
 * 没法测；现在依赖是构造器传入的，工厂可以单独测。</p>
 */
public class ViewModelFactoryTest {

    /** 测试用的最小 ViewModel，不依赖任何 Android 类 */
    public static class FakeViewModel extends ViewModel {
    }

    /** 另一个类型，用来验证“请求的类型和工厂产出的类型不一致” */
    public static class OtherViewModel extends ViewModel {
    }

    @Test
    public void of_createsTheGivenViewModel() {
        FakeViewModel expected = new FakeViewModel();
        ViewModelFactory factory = ViewModelFactory.of(() -> expected);

        ViewModel created = factory.create(FakeViewModel.class);

        assertSame(expected, created);
    }

    @Test
    public void create_wrongType_throwsImmediately() {
        ViewModelFactory factory = ViewModelFactory.of(FakeViewModel::new);

        assertThrows(IllegalArgumentException.class,
                () -> factory.create(OtherViewModel.class));
    }
}
