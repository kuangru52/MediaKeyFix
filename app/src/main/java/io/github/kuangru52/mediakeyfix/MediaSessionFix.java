package io.github.kuangru52.mediakeyfix;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;

import io.github.libxposed.api.XposedModule;

/**
 * 在宿主应用内挂载一个保持活跃的代理 {@link MediaSession}。
 *
 * 背景：微信公众号 / 小程序、Telegram 里的音频节目只弹了一条带按钮的通知，
 * 并没有按音乐应用规范维护一个活跃的 MediaSession。于是蓝牙耳机的按键
 * （媒体键）在暂停后失去投递目标：只能暂停，无法继续。
 *
 * 做法：
 * 1. 识别媒体通知，解析其上的 播放 / 暂停 / 上一首 / 下一首 按钮及其 PendingIntent；
 * 2. 创建代理 MediaSession 并始终 setActive(true)，把通知绑定到该会话；
 * 3. 耳机媒体键到达代理会话后，转去触发通知上已有的对应 PendingIntent，
 *    复用宿主自己的播放 / 暂停逻辑，不依赖其内部类。
 */
class MediaSessionFix {

    private static final int STATE_UNKNOWN = 0;
    private static final int STATE_PLAYING = 1;
    private static final int STATE_PAUSED = 2;
    private static final String TAG = "MediaKeyFix";

    private final XposedModule module;
    private Context appContext;
    private MediaSession session;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private MediaNotificationRecord record;
    private int observedState = STATE_UNKNOWN;
    private int inferredState = STATE_UNKNOWN;

    MediaSessionFix(XposedModule module) {
        this.module = module;
    }

    void attachContext(Context ctx) {
        if (ctx != null) appContext = ctx;
    }

    // ------------------------------------------------------------------
    // 通知捕获
    // ------------------------------------------------------------------

    void handleNotification(Notification n) {
        if (n == null || !isMediaNotification(n)) return;

        record = MediaNotificationRecord.from(n);
        ensureSession();

        try {
            Bundle extras = n.extras;
            if (extras != null && session != null) {
                // 把这条通知绑定到保持活跃的代理会话上，系统媒体键就会投递给我们
                extras.putParcelable(Notification.EXTRA_MEDIA_SESSION, session.getSessionToken());
            }
            updateMetadata(n);
        } catch (Throwable t) {
            log(t);
        }

        // 用通知按钮形态推断当前播放状态
        inferredState = record.showsPauseIcon ? STATE_PLAYING : STATE_PAUSED;
        refreshPlaybackState();
    }

    void onCancel() {
        record = null;
    }

    private boolean isMediaNotification(Notification n) {
        Bundle ex = n.extras;
        if (ex == null) return false;
        if (ex.containsKey(Notification.EXTRA_MEDIA_SESSION)) return true;

        Notification.Action[] actions = n.actions;
        if (actions == null || actions.length == 0) return false;

        if (Notification.CATEGORY_TRANSPORT.equals(n.category)) return true;
        for (Notification.Action a : actions) {
            if (a != null && MediaNotificationRecord.classify(a) != ActionRole.OTHER) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------
    // 代理 MediaSession
    // ------------------------------------------------------------------

    synchronized void ensureSession() {
        if (session != null) return;
        if (appContext == null) return;
        try {
            session = new MediaSession(appContext, "MediaKeyFix-Proxy");
            session.setCallback(new ProxyCallback(), mainHandler);
            session.setActive(true);
            refreshPlaybackState();
        } catch (Throwable t) {
            log(t);
        }
    }

    /** 观察宿主自己上报的播放状态，用来更准确地判断播放 / 暂停。 */
    void observePlaybackState(PlaybackState state) {
        if (state == null) return;
        int st = state.getState();
        if (st == PlaybackState.STATE_PLAYING) {
            observedState = STATE_PLAYING;
        } else if (st == PlaybackState.STATE_PAUSED) {
            observedState = STATE_PAUSED;
        }
    }

    private final class ProxyCallback extends MediaSession.Callback {
        @Override
        public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
            if (mediaButtonIntent == null) return false;
            KeyEvent event = mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
            if (event == null) return false;
            dispatchKey(event.getKeyCode());
            return true;
        }

        @Override
        public void onPlay() {
            dispatchKey(KeyEvent.KEYCODE_MEDIA_PLAY);
        }

        @Override
        public void onPause() {
            dispatchKey(KeyEvent.KEYCODE_MEDIA_PAUSE);
        }

        @Override
        public void onSkipToNext() {
            dispatchKey(KeyEvent.KEYCODE_MEDIA_NEXT);
        }

        @Override
        public void onSkipToPrevious() {
            dispatchKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        }

        @Override
        public void onStop() {
            dispatchKey(KeyEvent.KEYCODE_MEDIA_STOP);
        }
    }

    // ------------------------------------------------------------------
    // 按键分发
    // ------------------------------------------------------------------

    private void dispatchKey(int keyCode) {
        mainHandler.post(() -> {
            MediaNotificationRecord rec = record;
            if (rec == null) return;
            try {
                switch (keyCode) {
                    case KeyEvent.KEYCODE_MEDIA_PLAY:
                        send(firstNonNull(rec.playAction, rec.playPauseAction, rec.contentIntent));
                        inferredState = STATE_PLAYING;
                        break;
                    case KeyEvent.KEYCODE_MEDIA_PAUSE:
                        send(firstNonNull(rec.pauseAction, rec.playPauseAction, rec.contentIntent));
                        inferredState = STATE_PAUSED;
                        break;
                    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                        if (currentState() == STATE_PLAYING) {
                            send(firstNonNull(rec.pauseAction, rec.playPauseAction, rec.contentIntent));
                            inferredState = STATE_PAUSED;
                        } else {
                            send(firstNonNull(rec.playAction, rec.playPauseAction, rec.contentIntent));
                            inferredState = STATE_PLAYING;
                        }
                        break;
                    case KeyEvent.KEYCODE_MEDIA_NEXT:
                        send(rec.nextAction);
                        break;
                    case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                        send(rec.prevAction);
                        break;
                    case KeyEvent.KEYCODE_MEDIA_STOP:
                        send(firstNonNull(rec.stopAction, rec.contentIntent));
                        inferredState = STATE_PAUSED;
                        break;
                    default:
                        break;
                }
                refreshPlaybackState();
            } catch (Throwable t) {
                log(t);
            }
        });
    }

    private void send(PendingIntent pi) {
        if (pi == null) return;
        try {
            pi.send();
        } catch (PendingIntent.CanceledException e) {
            log(e);
        }
    }

    private static PendingIntent firstNonNull(PendingIntent... items) {
        for (PendingIntent p : items) {
            if (p != null) return p;
        }
        return null;
    }

    private int currentState() {
        return observedState != STATE_UNKNOWN ? observedState : inferredState;
    }

    private void refreshPlaybackState() {
        if (session == null) return;
        int state = currentState() == STATE_PLAYING
                ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED;
        long actions = PlaybackState.ACTION_PLAY
                | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_SKIP_TO_NEXT
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS;
        PlaybackState.Builder b = new PlaybackState.Builder();
        b.setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f);
        b.setActions(actions);
        session.setPlaybackState(b.build());
    }

    private void updateMetadata(Notification n) {
        if (session == null || n.extras == null) return;
        Bundle ex = n.extras;
        CharSequence title = ex.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence artist = ex.getCharSequence(Notification.EXTRA_TEXT);
        MediaMetadata.Builder mb = new MediaMetadata.Builder();
        if (title != null) mb.putString(MediaMetadata.METADATA_KEY_TITLE, title.toString());
        if (artist != null) mb.putString(MediaMetadata.METADATA_KEY_ARTIST, artist.toString());
        session.setMetadata(mb.build());
    }

    private void log(Throwable t) {
        module.log(Log.ERROR, TAG, t.toString(), t);
    }
}
