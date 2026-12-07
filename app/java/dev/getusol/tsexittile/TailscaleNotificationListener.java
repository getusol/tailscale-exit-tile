package dev.getusol.tsexittile;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.service.quicksettings.TileService;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TailscaleNotificationListener extends NotificationListenerService {
    // Tailscale status notification text format: "Using exit node (archlinux)"
    private static final Pattern PAREN_NODE = Pattern.compile("\\(([^()]+)\\)");
    private static volatile TailscaleNotificationListener instance;

    public static boolean isPermissionGranted(Context ctx) {
        String flat = Settings.Secure.getString(ctx.getContentResolver(), "enabled_notification_listeners");
        if (flat == null) return false;
        String expected = new ComponentName(ctx, TailscaleNotificationListener.class).flattenToString();
        String expectedShort = new ComponentName(ctx, TailscaleNotificationListener.class).flattenToShortString();
        return flat.contains(expected) || flat.contains(expectedShort);
    }

    public static boolean syncNow() {
        TailscaleNotificationListener svc = instance;
        if (svc == null) return false;
        svc.readActiveTailscaleNotification();
        return true;
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        readActiveTailscaleNotification();
    }

    @Override
    public void onListenerDisconnected() {
        instance = null;
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn != null && TailscaleBridge.TS_PACKAGE.equals(sbn.getPackageName())) {
            readActiveTailscaleNotification();
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null && TailscaleBridge.TS_PACKAGE.equals(sbn.getPackageName())) {
            readActiveTailscaleNotification();
        }
    }

    private void readActiveTailscaleNotification() {
        StatusBarNotification[] active;
        try {
            active = getActiveNotifications();
        } catch (Throwable t) {
            return;
        }
        if (active == null) return;

        boolean vpnConnected = false;
        String observedNode = "";

        for (StatusBarNotification sbn : active) {
            if (!TailscaleBridge.TS_PACKAGE.equals(sbn.getPackageName())) continue;
            Notification n = sbn.getNotification();
            if (n == null || n.extras == null) continue;
            Bundle extras = n.extras;
            CharSequence titleCs = extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence textCs = extras.getCharSequence(Notification.EXTRA_TEXT);
            String title = titleCs == null ? "" : titleCs.toString();
            String text = textCs == null ? "" : textCs.toString();

            // Tailscale status notification id is 1 on channel "tailscale-status"
            if (sbn.getId() == 1 || "tailscale-status".equals(n.getChannelId())) {
                vpnConnected = !title.toLowerCase().contains("disconnect")
                        && !title.contains("未连接")
                        && !title.isEmpty();
                if (!text.isEmpty()) {
                    Matcher m = PAREN_NODE.matcher(text);
                    if (m.find()) {
                        observedNode = m.group(1).trim();
                    } else {
                        String configured = Prefs.getExitNode(this);
                        if (text.contains(configured)) {
                            observedNode = configured;
                        }
                    }
                }
                break;
            }
        }

        Prefs.updateObservedState(this, vpnConnected, observedNode);
        TileService.requestListeningState(this, new ComponentName(this, ExitNodeTileService.class));
    }
}
