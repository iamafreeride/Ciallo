package com.quickpaste.app;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * Keeps the quick-paste notification alive while the UI is hidden.
 */
public class SnippetService extends Service {
    static final String ACTION_REFRESH = "com.quickpaste.app.action.REFRESH";

    static void ensureRunning(Context context) {
        if (!Notifications.canPost(context)) {
            return;
        }
        Intent intent = new Intent(context, SnippetService.class);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (RuntimeException ignored) {
            // Background-start restrictions or a revoked permission: the UI will retry.
        }
    }

    static void refresh(Context context) {
        if (!Notifications.canPost(context)) {
            return;
        }
        Intent intent = new Intent(context, SnippetService.class);
        intent.setAction(ACTION_REFRESH);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (RuntimeException ignored) {
            // Nothing to do if the OS refuses a background start.
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Notifications.ensureChannel(this);
        startInForeground();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startInForeground();
        return START_STICKY;
    }

    private void startInForeground() {
        Notification notification = Notifications.build(this);
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                        Notifications.NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(Notifications.NOTIFICATION_ID, notification);
            }
        } catch (RuntimeException ignored) {
            stopSelf();
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
