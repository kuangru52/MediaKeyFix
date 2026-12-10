# 媒体按键修复（MediaKeyFix）

修复微信公众号 / 小程序、Telegram 内音频节目：蓝牙耳机只能暂停、暂停后无法继续播放的问题。

## 它解决什么问题

正规音乐 App 会按系统规范维护一个活跃的媒体会话（MediaSession），蓝牙耳机的播放 / 暂停 / 切歌按键由系统投递到播放器。

而微信公众号 / 小程序、Telegram 里的音频节目只弹了一条带按钮的通知，并没有维护持续活跃的媒体会话。于是：

- 正在播放时，暂停键偶尔还能触达播放器；
- 一旦暂停，会话失活，耳机按键就失去投递目标，**无法再继续播放**。

本模块在宿主应用内挂载一个保持活跃的代理媒体会话，把耳机媒体键转发到通知栏已有的播放 / 暂停 / 上下首按钮上，复用应用自己的播放逻辑，不依赖其内部类。

## 支持的应用

| 应用 | 包名 |
| --- | --- |
| 微信 | `com.tencent.mm` |
| 微信（部分渠道） | `com.tencent.wechat` |
| Telegram 官方 | `org.telegram.messenger` |
| Telegram Beta | `org.telegram.messenger.beta` |
| Challegram | `org.thunderdog.challegram` |
| Nekogram | `com.exteremine.messenger` |
| Nekogram 分支 | `tw.nekomimi.nekogram` |
| ForkGram | `org.forkgram.messenger` |
| Polar 客户端 | `me.polar.messenger` |

> 模块作用域在声明文件中配置；若需要其他应用，可在模块仓库反馈。

## 安装与启用

1. 在 LSPosed / 兼容框架管理器中安装并启用本模块；
2. 在模块作用域中勾选需要修复的应用（微信、Telegram 等）；
3. 重启目标应用（或重启手机 / 软重启 zygote）使模块生效；
4. 打开音频节目，用蓝牙耳机暂停后再按播放 / 中键，验证能否继续。

## 工作原理

1. Hook 通知发布，识别媒体通知，解析其上的播放 / 暂停 / 上一首 / 下一首按钮及其 PendingIntent；
2. 在宿主应用内创建代理媒体会话并始终保持活跃，把通知绑定到该会话；
3. 耳机媒体键到达代理会话后，转去触发通知上已有的对应按钮，复用应用自身的播放 / 暂停逻辑。

## 已知限制

- 依赖通知栏上**已经暴露播放 / 暂停按钮**；若某应用连通知按钮都没有，按键无从转发。
- 只处理媒体键（播放 / 暂停 / 上一首 / 下一首 / 停止），不做音量、进度拖动等映射。
- 个别宿主在暂停后仍保留旧会话且回调忽略播放键时，极少数情况下按键可能仍落到旧会话；如遇到请反馈具体应用与版本。

## 反馈与讨论

- 源码 / 问题反馈：https://github.com/kuangru52/MediaKeyFix
- 适用框架：LSPosed（libxposed API 102）及兼容框架
- 最低系统：Android 7.0（API 24）
