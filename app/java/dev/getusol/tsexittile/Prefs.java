package dev.getusol.tsexittile;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String FILE = "ts_exit_tile_prefs";
    private static final String KEY_EXIT_NODE = "exit_node";
    private static final String KEY_ALLOW_LAN = "allow_lan";
    private static final String KEY_BOOT_CONNECT = "boot_connect";
    private static final String KEY_BOOT_EXIT_NODE = "boot_exit_node";
    private static final String KEY_ACTIVE = "active";
    private static final String KEY_OBSERVED_NODE = "observed_node";
    private static final String KEY_VPN_CONNECTED = "vpn_connected";
    private static final String KEY_SYNCED = "synced";

    private static SharedPreferences sp(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String getExitNode(Context ctx) {
        String v = sp(ctx).getString(KEY_EXIT_NODE, "archlinux");
        return (v == null || v.trim().isEmpty()) ? "archlinux" : v.trim();
    }

    public static void setExitNode(Context ctx, String node) {
        sp(ctx).edit().putString(KEY_EXIT_NODE, node == null ? "" : node.trim()).apply();
    }

    public static boolean getAllowLan(Context ctx) {
        return sp(ctx).getBoolean(KEY_ALLOW_LAN, true);
    }

    public static void setAllowLan(Context ctx, boolean allow) {
        sp(ctx).edit().putBoolean(KEY_ALLOW_LAN, allow).apply();
    }

    public static boolean getBootConnect(Context ctx) {
        return sp(ctx).getBoolean(KEY_BOOT_CONNECT, true);
    }

    public static void setBootConnect(Context ctx, boolean enable) {
        sp(ctx).edit().putBoolean(KEY_BOOT_CONNECT, enable).apply();
    }

    public static boolean getBootExitNode(Context ctx) {
        return sp(ctx).getBoolean(KEY_BOOT_EXIT_NODE, false);
    }

    public static void setBootExitNode(Context ctx, boolean enable) {
        sp(ctx).edit().putBoolean(KEY_BOOT_EXIT_NODE, enable).apply();
    }

    public static boolean isActive(Context ctx) {
        return sp(ctx).getBoolean(KEY_ACTIVE, false);
    }

    public static void setActive(Context ctx, boolean active) {
        sp(ctx).edit().putBoolean(KEY_ACTIVE, active).apply();
    }

    public static String getObservedNode(Context ctx) {
        return sp(ctx).getString(KEY_OBSERVED_NODE, "");
    }

    public static boolean isVpnConnected(Context ctx) {
        return sp(ctx).getBoolean(KEY_VPN_CONNECTED, true);
    }

    public static boolean hasLiveSync(Context ctx) {
        return sp(ctx).getBoolean(KEY_SYNCED, false);
    }

    public static void updateObservedState(Context ctx, boolean vpnConnected, String observedNode) {
        boolean active = vpnConnected && observedNode != null && !observedNode.isEmpty();
        sp(ctx).edit()
                .putBoolean(KEY_SYNCED, true)
                .putBoolean(KEY_VPN_CONNECTED, vpnConnected)
                .putString(KEY_OBSERVED_NODE, observedNode == null ? "" : observedNode)
                .putBoolean(KEY_ACTIVE, active)
                .apply();
    }
}
