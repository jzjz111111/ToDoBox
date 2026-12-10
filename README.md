# ToDoBox

一个用 Java 写的本地待办 + 番茄钟 Android 应用，用于练习 MVVM、Room、AlarmManager 与 Material 3。

## 技术栈

| 项 | 版本 / 说明 |
|---|---|
| 语言 | Java 11 |
| minSdk / targetSdk | 24 / 36 |
| 构建 | AGP 8.13.2、Gradle 8.14.3、Kotlin DSL |
| UI | Material 3、ViewBinding、ConstraintLayout |
| 数据 | Room 2.5.1、SharedPreferences、Android Keystore |
| 异步 | ExecutorService + Handler（Java，无协程） |
| 测试 | JUnit4，纯 JVM 单测 |

## 构建与测试

```bash
# 编译
./gradlew :app:assembleDebug

# 单元测试
./gradlew :app:testDebugUnitTest

# 安装
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

## 目录结构

```
com.example.helloworld_java
├── app/            Application、MainActivity、SplashActivity
├── di/             ViewModelFactory（手工依赖注入）
├── core/           与业务无关的通用类型（Event）
├── ui/             text（UiText）、theme、widget、format
├── feature/        按功能分包，每个包内是 Fragment/Activity + ViewModel + Adapter
│   ├── auth/       登录、注册
│   ├── home/       待办列表、任务编辑弹窗
│   ├── focus/      番茄钟
│   ├── stats/      统计
│   ├── profile/    个人资料、修改密码
│   └── settings/   设置（语言、主题、权限入口）
├── domain/         纯 Java 业务规则与接口，不依赖 Android
│   ├── TaskRules、PomodoroConfig、PasswordHasher
│   ├── model/     领域模型（TaskItem）
│   ├── repository/ 数据端口（TaskRepository）
│   └── reminder/   ReminderGateway、FocusPhaseGateway（端口）
└── data/
    ├── local/      Room（database/dao/entity）、prefs、security
    ├── mapper/     Entity ↔ 领域模型的转换（TaskMapper）
    ├── repository/ 端口实现（RoomTaskRepository 等）
    ├── model/      跨层数据载体（UserProfile）
    └── platform/reminder/  AlarmManager 实现、通知、广播接收器
```

## 分层规则

依赖方向只有一条：

```
feature(UI) ──> domain <── data
                   ↑
                   di（负责装配）
```

- `feature` 只依赖 `domain` 与 `di`，不直接碰 DAO、SharedPreferences、AlarmManager。
- `domain` 不 import 任何 `android.*`，因此可以在 `test/` 里直接跑。
- `data` 负责实现：Room、偏好设置、文件、系统服务。
- 跨层传递用 `domain.model`（如 `TaskItem`）；Room 实体只在 `data.local` 与 `data.mapper` 内部出现。
- 实体与领域模型的转换只允许写在 `data.mapper`：只让数据层同时认识两边，依赖方向才不会反过来。

## 命名约定

| 类别 | 规则 | 示例 |
|---|---|---|
| 布局 | `类型_用途` | `activity_main`、`fragment_home`、`dialog_task_editor`、`item_task` |
| 图标 | `ic_用途_尺寸` | `ic_edit_24` |
| 背景 | `bg_用途` | `bg_stat_tile` |
| 颜色状态 | 放 `res/color/`，`用途_状态` | `bottom_nav_item_color` |
| 字符串 | 小写下划线，`模块_用途` | `settings_language` |
| id | `控件缩写_用途`：tv/et/btn/iv/rv/til/sp/row | `row_night_mode` |
| 类 | 实体用名词；角色用后缀 Activity/Fragment/ViewModel/Repository/Dao/Adapter/Receiver | `PomodoroRecordDao` |
| 测试 | `<被测类>Test` | `TaskRulesTest` |

## 关键实现

| 能力 | 实现位置 |
|---|---|
| 到点提醒 | `ReminderScheduler`（AlarmManager）→ `AlarmReceiver` → `NotificationHelper` |
| 重启/覆盖安装自愈 | `BootReceiver`、`PackageReplacedReceiver` → `rescheduleAll` |
| 番茄阶段提醒 | `AndroidFocusPhaseGateway` → `FocusPhaseReceiver` |
| 密码存储 | `PasswordHasher`（SHA-256 + 盐）、`SecretStore`（Keystore 加密记住密码） |
| 语言切换 | `AppCompatDelegate.setApplicationLocales` + `locales_config.xml` |
| 主题 | `ThemeManager` + `values-night` + 4 套主色 |

## 测试

`app/src/test` 下 12 个用例：`PasswordHasherTest`、`TaskRulesTest`、`TodoTaskTest`、`ViewModelFactoryTest`。

## 已知待办

- 真机回归：启动、增删改、提醒、番茄钟、主题与语言切换
- `UserProfile`、`PomodoroRecord` 尚未领域模型化（仍在 `data.model` / `entity`）
- `TaskRepository` 已有接口，但还没有针对它的假实现与 ViewModel 单测
- 平板两栏布局
