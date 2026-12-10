package io.github.kuangru52.mediakeyfix;

import android.app.Notification;
import android.app.PendingIntent;
import android.graphics.drawable.Icon;

import java.lang.reflect.Field;

/**
 * 解析一条媒体通知，把上面的按钮按语义角色映射到对应的 PendingIntent。
 * 不依赖宿主应用的内部类，只读取通知本身已经暴露出来的操作。
 */
class MediaNotificationRecord {

    PendingIntent contentIntent;
    PendingIntent playAction;
    PendingIntent pauseAction;
    PendingIntent playPauseAction;
    PendingIntent prevAction;
    PendingIntent nextAction;
    PendingIntent stopAction;
    /** 当前可见的主按钮是否为暂停图标（即正在播放）。 */
    boolean showsPauseIcon;

    static MediaNotificationRecord from(Notification n) {
        MediaNotificationRecord r = new MediaNotificationRecord();
        if (n == null) return r;
        r.contentIntent = n.contentIntent;

        Notification.Action[] actions = n.actions;
        if (actions == null) return r;

        for (Notification.Action a : actions) {
            if (a == null || a.actionIntent == null) continue;
            ActionRole role = classify(a);
            switch (role) {
                case PLAY:
                    r.playAction = a.actionIntent;
                    r.playPauseAction = a.actionIntent;
                    break;
                case PAUSE:
                    r.pauseAction = a.actionIntent;
                    r.playPauseAction = a.actionIntent;
                    r.showsPauseIcon = true;
                    break;
                case PLAY_PAUSE:
                    r.playPauseAction = a.actionIntent;
                    break;
                case PREV:
                    r.prevAction = a.actionIntent;
                    break;
                case NEXT:
                    r.nextAction = a.actionIntent;
                    break;
                case STOP:
                    r.stopAction = a.actionIntent;
                    break;
                default:
                    break;
            }
        }
        return r;
    }

    /** 根据按钮标题 / 图标判定其语义角色。 */
    static ActionRole classify(Notification.Action a) {
        CharSequence t = a.title;
        String title = t == null ? "" : t.toString().toLowerCase().trim();
        int iconRes = iconResId(a);

        if (title.contains("暂停") || title.contains("pause")) return ActionRole.PAUSE;
        if (title.contains("播放") || title.contains("play")) return ActionRole.PLAY;
        if (title.contains("上一首") || title.contains("previous") || title.contains("prev")) return ActionRole.PREV;
        if (title.contains("下一首") || title.contains("next")) return ActionRole.NEXT;
        if (title.contains("停止") || title.contains("stop")) return ActionRole.STOP;

        switch (iconRes) {
            case android.R.drawable.ic_media_pause:
                return ActionRole.PAUSE;
            case android.R.drawable.ic_media_play:
                return ActionRole.PLAY;
            case android.R.drawable.ic_media_previous:
            case android.R.drawable.ic_media_rew:
                return ActionRole.PREV;
            case android.R.drawable.ic_media_next:
            case android.R.drawable.ic_media_ff:
                return ActionRole.NEXT;
            default:
                return ActionRole.OTHER;
        }
    }

    private static int iconResId(Notification.Action a) {
        try {
            Field field = Notification.Action.class.getDeclaredField("icon");
            field.setAccessible(true);
            Object icon = field.get(a);
            if (icon instanceof Integer) return (Integer) icon;
            if (icon instanceof Icon) return ((Icon) icon).getResId();
        } catch (Throwable ignored) {
        }
        return 0;
    }
}
