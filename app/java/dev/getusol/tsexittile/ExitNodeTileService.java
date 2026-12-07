package dev.getusol.tsexittile;

import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class ExitNodeTileService extends TileService {
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public void onStartListening() {
        super.onStartListening();
        TailscaleNotificationListener.syncNow();
        refreshTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        boolean synced = TailscaleNotificationListener.isPermissionGranted(this) && Prefs.hasLiveSync(this);
        if (synced && !Prefs.isVpnConnected(this)) {
            TailscaleBridge.connectVpn(this);
            Tile tile = getQsTile();
            if (tile != null) {
                tile.setState(Tile.STATE_INACTIVE);
                tile.setSubtitle("连接中...");
                tile.updateTile();
            }
            handler.postDelayed(() -> {
                TailscaleNotificationListener.syncNow();
                refreshTile();
            }, 2500);
            return;
        }

        String targetNode = Prefs.getExitNode(this);
        boolean currentlyActive = Prefs.isActive(this);

        if (currentlyActive) {
            TailscaleBridge.clearExitNode(this);
            Prefs.setActive(this, false);
        } else {
            TailscaleBridge.useExitNode(this, targetNode, Prefs.getAllowLan(this));
            Prefs.setActive(this, true);
        }

        refreshTile();

        // Reconcile against live Tailscale notification once UseExitNodeWorker finishes
        handler.postDelayed(() -> {
            if (TailscaleNotificationListener.syncNow()) {
                refreshTile();
            }
        }, 1500);
    }

    private void refreshTile() {
        Tile tile = getQsTile();
        if (tile == null) return;

        boolean active = Prefs.isActive(this);
        String configured = Prefs.getExitNode(this);
        String observed = Prefs.getObservedNode(this);
        boolean synced = TailscaleNotificationListener.isPermissionGranted(this) && Prefs.hasLiveSync(this);

        tile.setIcon(Icon.createWithResource(this, R.drawable.ic_tile_exit));
        tile.setLabel(getString(R.string.tile_label));
        if (synced && !Prefs.isVpnConnected(this)) {
            tile.setState(Tile.STATE_INACTIVE);
            tile.setSubtitle("VPN 未连");
        } else if (active) {
            tile.setState(Tile.STATE_ACTIVE);
            tile.setSubtitle((synced && !observed.isEmpty()) ? observed : configured);
        } else {
            tile.setState(Tile.STATE_INACTIVE);
            tile.setSubtitle("None");
        }
        tile.updateTile();
    }
}
