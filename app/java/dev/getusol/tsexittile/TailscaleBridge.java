package dev.getusol.tsexittile;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

public final class TailscaleBridge {
    public static final String TS_PACKAGE = "com.tailscale.ipn";
    private static final String TS_RECEIVER = "com.tailscale.ipn.IPNReceiver";
    private static final String TS_ACTIVITY = "com.tailscale.ipn.MainActivity";

    private static final String ACTION_USE_EXIT_NODE = "com.tailscale.ipn.USE_EXIT_NODE";
    private static final String ACTION_CONNECT_VPN = "com.tailscale.ipn.CONNECT_VPN";

    public static void useExitNode(Context ctx, String exitNode, boolean allowLanAccess) {
        Intent intent = new Intent(ACTION_USE_EXIT_NODE);
        intent.setComponent(new ComponentName(TS_PACKAGE, TS_RECEIVER));
        intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        intent.putExtra("exitNode", exitNode);
        intent.putExtra("allowLanAccess", allowLanAccess);
        ctx.sendBroadcast(intent);
    }

    public static void clearExitNode(Context ctx) {
        Intent intent = new Intent(ACTION_USE_EXIT_NODE);
        intent.setComponent(new ComponentName(TS_PACKAGE, TS_RECEIVER));
        intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        ctx.sendBroadcast(intent);
    }

    public static void connectVpn(Context ctx) {
        Intent intent = new Intent(ACTION_CONNECT_VPN);
        intent.setComponent(new ComponentName(TS_PACKAGE, TS_RECEIVER));
        intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
        ctx.sendBroadcast(intent);
    }

    public static void openTailscaleHidden(Context ctx) {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(TS_PACKAGE, TS_ACTIVITY));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        ctx.startActivity(intent);
    }
}
