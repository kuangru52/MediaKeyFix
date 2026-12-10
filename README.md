# 媒体按键修复（MediaKeyFix）

一个按 **libxposed / LSPosed API 102** 规范编写的模块，修复 **微信公众号 / 小程序、Telegram**
里的音频节目：蓝牙耳机只能暂停、暂停后无法继续播放的问题。

## 问题背景

正规音乐 App 会按系统规范维护一个 **活跃的 MediaSession（媒体会话）**，
蓝牙耳机的播放 / 暂停 / 切歌按键由系统通过这个会话投递到播放器。

而微信公众号 / 小程序、Telegram 里的音频节目只弹了一条带按钮的通知，
并没有维护一个持续活跃的媒体会话。于是：

- 正在播放时，暂停键还能偶尔触达播放器；
- 一旦暂停，会话失活，耳机按键就失去投递目标，**无法再继续播放**。

## 模块原理

模块被框架加载到目标应用进程后，做了三件事：

1. **Hook 通知发布**：识别媒体通知，解析通知上的 播放 / 暂停 / 上一首 / 下一首 按钮及其 `PendingIntent`；
2. **挂载常驻代理 MediaSession**：在宿主应用内创建代理媒体会话并始终保持 `active`，把通知绑定到该会话；
3. **转发耳机按键**：媒体键到达代理会话后，转去触发通知上已有的对应 `PendingIntent`，
   复用宿主自己的播放 / 暂停逻辑，**不依赖宿主内部类**。

## 模块声明（API 102 规范）

入口与元数据都放在 `app/src/main/resources/META-INF/xposed/`：

| 文件 | 作用 |
| --- | --- |
| `java_init.list` | 入口类全限定名（继承 `io.github.libxposed.api.XposedModule`） |
| `module.prop` | `minApiVersion=102`、`targetApiVersion=102`、`staticScope`、`exceptionMode=protective` |
| `scope.list` | 作用域包名，一行一个 |

Manifest 只保留标准 `android:label` / `android:description` / `android:icon`，
不再使用旧式 `xposedmodule` / `xposedscope` 元数据。

## 默认作用域

见 `app/src/main/resources/META-INF/xposed/scope.list`：

| 包名 | 说明 |
| --- | --- |
| `com.tencent.mm` | 微信 |
| `com.tencent.wechat` | 微信（部分渠道） |
| `org.telegram.messenger` | Telegram 官方 |
| `org.telegram.messenger.beta` | Telegram Beta |
| `org.thunderdog.challegram` | Challegram |
| `com.exteremine.messenger` | Nekogram（墙裂反对使用neko） |
| `tw.nekomimi.nekogram` | Nekogram 分支（墙裂反对使用neko） |
| `org.forkgram.messenger` | ForkGram |
| `me.polar.messenger` | Polar 客户端 |

框架只会把模块加载到 `scope.list` 声明的作用域应用中。

## 安装与启用

1. 把 `dist/MediaKeyFix-v1.0.0.apk` 安装到手机（debug 签名，可直接安装）；
2. 在 LSPosed / 框架管理器中启用本模块，勾选需要修复的应用（微信 / Telegram 等）；
3. 重启目标应用（或重启手机 / 软重启 zygote）使模块生效；
4. 打开微信里的音频节目，用蓝牙耳机暂停后再按播放 / 中键，验证能否继续。

## 新增作用域应用

编辑 `app/src/main/resources/META-INF/xposed/scope.list`，加入目标包名后重新构建即可。

## 构建

- JDK 17、Android SDK（compileSdk 35，minSdk 24）
- Gradle 8.9 / AGP 8.3.2
- 依赖：`compileOnly 'io.github.libxposed:api:102.0.0'`（仅编译期，不打包进 APK）

```bash
./gradlew assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

## 代码结构

```
app/src/main/java/io/github/kuangru52/mediakeyfix/
├── MediaKeyFixModule.java        # API 102 入口：XposedModule 生命周期 + 安装钩子
├── MediaSessionFix.java          # 代理 MediaSession、通知解析、按键转发
├── MediaNotificationRecord.java  # 解析通知按钮的语义角色与 PendingIntent
└── ActionRole.java               # 按钮角色枚举（播放/暂停/上一首/下一首/停止）
```

## 已知限制

- 方案依赖通知栏上**已经暴露了播放 / 暂停按钮**；若某应用连通知按钮都没有，按键无从转发。
- 只处理媒体键（播放 / 暂停 / 上一首 / 下一首 / 停止），不做音量、进度拖动等映射。
- 个别宿主若在暂停后仍保留旧会话且回调忽略播放键，极少数情况下按键可能仍落到旧会话；
  如遇到，请反馈具体应用与版本，再针对性补 Hook。
