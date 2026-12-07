package dev.getusol.tsexittile;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        if (!Prefs.getBootConnect(context)) return;

        TailscaleBridge.connectVpn(context);
        if (Prefs.getBootExitNode(context)) {
            final Context appCtx = context.getApplicationContext();
            final PendingResult pr = goAsync();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    TailscaleBridge.useExitNode(appCtx, Prefs.getExitNode(appCtx), Prefs.getAllowLan(appCtx));
                } finally {
                    pr.finish();
                }
            }, 4000);
        }
    }
}
