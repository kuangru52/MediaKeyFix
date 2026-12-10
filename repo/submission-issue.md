# 提交申请（提交到 Xposed-Modules-Repo/submission）

## 提交前检查清单

- [ ] GitHub 账号的组织成员身份设为**公开**（使用 `io.github.` 前缀的必需要求）：
      GitHub → Settings → Profile → 确认成员列表公开；
- [x] 包名合规：`io.github.kuangru52.mediakeyfix`
- [x] 仓库存在有效 Release 且附带 APK：Tag `1-1.0.0`
- [x] 源码 / 主页链接：https://github.com/kuangru52/MediaKeyFix

## Issue 标题

```
[submission] io.github.kuangru52.mediakeyfix
```

## Issue 正文（可直接粘贴）

```
**Name**: 媒体按键修复（MediaKeyFix）

**Description**:
修复微信公众号 / 小程序、Telegram 内音频节目蓝牙耳机只能暂停、暂停后无法继续播放的问题。
模块在宿主应用内挂载常驻代理媒体会话，把耳机媒体键（播放 / 暂停 / 上一首 / 下一首 / 停止）转发到通知栏已有的对应按钮，复用应用自身的播放 / 暂停逻辑，不依赖宿主内部类。

**Package**: io.github.kuangru52.mediakeyfix

**Link**: https://github.com/kuangru52/MediaKeyFix

**Home Page**: https://github.com/kuangru52/MediaKeyFix

**Latest Release**: 1.0.0
- Tag: `1-1.0.0`
- APK: https://github.com/kuangru52/MediaKeyFix/releases/download/1-1.0.0/MediaKeyFix-v1.0.0.apk

**Scope**: 微信（`com.tencent.mm` / `com.tencent.wechat`）、Telegram 官方及 Beta、Challegram、Nekogram、ForkGram、Polar 等常见客户端。

**Requires**: LSPosed（libxposed API 102）及兼容框架；Android 7.0（API 24）及以上。
```

## 提交后流程

1. 机器人自动创建仓库 `Xposed-Modules-Repo/io.github.kuangru52.mediakeyfix`，并邀请你成为维护者；
2. 把 `repo/README.md` 内容填入仓库主页，`repo/SUMMARY.txt` 内容填到仓库简介（Description）；
3. Release 信息机器人会依据已上传的 APK 自动识别；
4. 等待扫描收录，约 3 个工作日内出现在 LSPosed 客户端在线仓库。
