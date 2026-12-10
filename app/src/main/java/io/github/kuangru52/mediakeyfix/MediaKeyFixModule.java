package io.github.kuangru52.mediakeyfix;

import android.app.Notification;
import android.content.Context;
import android.media.session.PlaybackState;
import android.util.Log;

import java.lang.reflect.Method;

import io.github.libxposed.api.XposedInterface.Chain;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import io.github.libxposed.api.XposedModule;

/**
 * LSPosed / libxposed API 102 模块入口。
 * 作用域由 META-INF/xposed/scope.list 声明，框架只会把本模块加载到对应应用进程。
 */
public final class MediaKeyFixModule extends XposedModule {

    private static final String TAG = "MediaKeyFix";
    private static final String SELF_PACKAGE = "io.github.kuangru52.mediakeyfix";

    private final MediaSessionFix fix = new MediaSessionFix(this);

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        log(Log.INFO, TAG, "Loaded in process " + param.getProcessName()
                + " with " + getFrameworkName() + " API " + getApiVersion());
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        String pkg = param.getPackageName();
        if (SELF_PACKAGE.equals(pkg)) return;
        try {
            installHooks(param.getClassLoader());
            log(Log.INFO, TAG, "Hooks installed for " + pkg);
        } catch (Throwable t) {
            log(Log.ERROR, TAG, "Failed to install hooks for " + pkg, t);
        }
    }

    private void installHooks(ClassLoader cl) throws Exception {
        // 捕获宿主 Application 上下文
        Class<?> cwCls = Class.forName("android.content.ContextWrapper", false, cl);
        Method attachBase = cwCls.getDeclaredMethod("attachBaseContext", Context.class);
        hook(attachBase)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    Object ctx = chain.getArg(0);
                    if (ctx instanceof Context) fix.attachContext((Context) ctx);
                    return chain.proceed();
                });

        Class<?> appCls = Class.forName("android.app.Application", false, cl);
        Method onCreate = appCls.getDeclaredMethod("onCreate");
        hook(onCreate)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    fix.attachContext((Context) chain.getThisObject());
                    fix.ensureSession();
                    return chain.proceed();
                });

        // 通知发布 / 取消
        Class<?> nmCls = Class.forName("android.app.NotificationManager", false, cl);

        Method notifyInt = nmCls.getMethod("notify", int.class, Notification.class);
        hook(notifyInt)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    fix.handleNotification(extractNotification(chain));
                    return chain.proceed();
                });

        Method notifyStr = nmCls.getMethod("notify", String.class, int.class, Notification.class);
        hook(notifyStr)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    fix.handleNotification(extractNotification(chain));
                    return chain.proceed();
                });

        Method cancelInt = nmCls.getMethod("cancel", int.class);
        hook(cancelInt)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    fix.onCancel();
                    return chain.proceed();
                });

        Method cancelStr = nmCls.getMethod("cancel", String.class, int.class);
        hook(cancelStr)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    fix.onCancel();
                    return chain.proceed();
                });

        Method cancelAll = nmCls.getMethod("cancelAll");
        hook(cancelAll)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    fix.onCancel();
                    return chain.proceed();
                });

        // 观察宿主自己上报的播放状态
        Class<?> msCls = Class.forName("android.media.session.MediaSession", false, cl);
        Method setPlaybackState = msCls.getMethod("setPlaybackState", PlaybackState.class);
        hook(setPlaybackState)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    fix.observePlaybackState((PlaybackState) chain.getArg(0));
                    return chain.proceed();
                });
    }

    private static Notification extractNotification(Chain chain) {
        for (Object arg : chain.getArgs()) {
            if (arg instanceof Notification) return (Notification) arg;
        }
        return null;
    }
}
