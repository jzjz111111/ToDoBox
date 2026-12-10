package com.example.helloworld_java.feature.location;

import android.content.Context;

import com.baidu.location.LocationClient;
import com.baidu.mapapi.SDKInitializer;

/**
 * 百度地图 SDK 的初始化入口（懒加载）。
 *
 * <p>为什么不再放在 {@link com.example.helloworld_java.ToDoBoxApp#onCreate()} 里：</p>
 * <ul>
 *   <li>Application.onCreate 在“任何进程被创建”时都会执行，包括系统为了发一条
 *       提醒广播而冷启动进程。地图 SDK 加载要几百毫秒、会读鉴权文件、可能联网，
 *       放在这里等于让“发一条通知”先付出加载地图的代价；</li>
 *   <li>SDK 初始化一旦抛异常，整个进程直接崩溃 —— 通知也就发不出去了。</li>
 * </ul>
 *
 * <p>所以改成：谁要用地图，谁在用到之前初始化。目前只有
 * {@link LocationActivity} 用到，而且必须在 {@code setContentView} 之前调用 ——
 * 因为布局里的 {@code MapView} 是在 setContentView 时被创建的，创建时就会用到 SDK。</p>
 *
 * <p>{@code synchronized} + 静态标记：保证多次进入页面只真正初始化一次。</p>
 */
public final class BaiduMapInitializer {

    private static boolean initialized = false;

    private BaiduMapInitializer() {
    }

    public static synchronized void ensureInitialized(Context context) {
        if (initialized) {
            return;
        }
        Context appContext = context.getApplicationContext();
        // 百度 SDK 要求：先声明隐私协议已同意，再执行 initialize
        SDKInitializer.setAgreePrivacy(appContext, true);
        LocationClient.setAgreePrivacy(true);
        SDKInitializer.initialize(appContext);
        initialized = true;
    }
}
