# 提交申请（提交到 Xposed-Modules-Repo/submission）

## Issue 标题

```
[submission] io.github.kuangru52.mediakeyfix
```

## Issue 正文

```
**Name**: 媒体按键修复（MediaKeyFix）

**Description**:
修复微信公众号 / 小程序、Telegram 内音频节目蓝牙耳机只能暂停、暂停后无法继续播放的问题。
在宿主应用内挂载常驻代理媒体会话，把耳机媒体键转发到通知栏已有的播放 / 暂停 / 上下首按钮。

**Link**: https://github.com/kuangru52/MediaKeyFix

**Package**: io.github.kuangru52.mediakeyfix
```

## 提交后流程

1. 机器人自动创建仓库 `Xposed-Modules-Repo/io.github.kuangru52.mediakeyfix`，并邀请你成为维护者；
2. 把 `repo/README.md` 内容填入仓库主页，`repo/SUMMARY.txt` 内容填到仓库简介；
3. 新建 Release：Tag `1-1.0.0`，标题 `1.0.0`，正文粘贴 `repo/release-1.0.0.md`，上传本模块 APK；
4. 等待扫描收录，之后即可在 LSPosed 客户端在线仓库搜到。
