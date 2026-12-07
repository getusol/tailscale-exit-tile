package dev.getusol.tsexittile;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.service.quicksettings.TileService;
import android.text.InputType;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    private TextView statusView;
    private EditText nodeInput;
    private Switch allowLanSwitch;
    private Switch bootConnectSwitch;
    private Switch bootExitSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        hideFromRecents();

        int pad = dp(20);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("Tailscale Exit Node 磁贴");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        root.addView(title);

        statusView = new TextView(this);
        statusView.setPadding(0, dp(8), 0, dp(16));
        root.addView(statusView);

        TextView nodeLabel = new TextView(this);
        nodeLabel.setText("Exit Node 名称");
        root.addView(nodeLabel);

        nodeInput = new EditText(this);
        nodeInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        nodeInput.setSingleLine(true);
        nodeInput.setText(Prefs.getExitNode(this));
        root.addView(nodeInput);

        allowLanSwitch = makeSwitch("允许访问局域网 (allowLanAccess)", Prefs.getAllowLan(this));
        root.addView(allowLanSwitch);

        bootConnectSwitch = makeSwitch("开机自动连接 Tailscale", Prefs.getBootConnect(this));
        root.addView(bootConnectSwitch);

        bootExitSwitch = makeSwitch("开机同时启用 Exit Node", Prefs.getBootExitNode(this));
        root.addView(bootExitSwitch);

        Button saveBtn = makeButton("保存配置", v -> {
            savePrefs();
            Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
            updateStatusText();
        });
        root.addView(saveBtn);

        LinearLayout testRow = new LinearLayout(this);
        testRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        Button onBtn = makeButton("切到 Exit Node", v -> {
            savePrefs();
            TailscaleBridge.useExitNode(this, Prefs.getExitNode(this), Prefs.getAllowLan(this));
            Prefs.setActive(this, true);
            requestTileRefresh();
            Toast.makeText(this, "已发送：切到 " + Prefs.getExitNode(this), Toast.LENGTH_SHORT).show();
            updateStatusText();
        });
        Button offBtn = makeButton("切回 None", v -> {
            TailscaleBridge.clearExitNode(this);
            Prefs.setActive(this, false);
            requestTileRefresh();
            Toast.makeText(this, "已发送：切回 None", Toast.LENGTH_SHORT).show();
            updateStatusText();
        });
        testRow.addView(onBtn, half);
        testRow.addView(offBtn, half);
        root.addView(testRow);

        if (Build.VERSION.SDK_INT >= 33) {
            Button addTileBtn = makeButton("添加到控制中心磁贴", v -> requestAddTile());
            root.addView(addTileBtn);
        }

        Button syncBtn = makeButton("状态实时同步（通知使用权）", v -> {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        });
        root.addView(syncBtn);

        Button openTsBtn = makeButton("无痕打开 Tailscale（不留多任务卡片）", v -> {
            try {
                TailscaleBridge.openTailscaleHidden(this);
            } catch (Throwable t) {
                Toast.makeText(this, "无法打开 Tailscale: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(openTsBtn);

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideFromRecents();
        TailscaleNotificationListener.syncNow();
        updateStatusText();
    }

    private void hideFromRecents() {
        ActivityManager am = getSystemService(ActivityManager.class);
        if (am == null) return;
        List<ActivityManager.AppTask> tasks = am.getAppTasks();
        if (tasks != null) {
            for (ActivityManager.AppTask task : tasks) {
                task.setExcludeFromRecents(true);
            }
        }
    }

    private void savePrefs() {
        Prefs.setExitNode(this, nodeInput.getText().toString());
        Prefs.setAllowLan(this, allowLanSwitch.isChecked());
        Prefs.setBootConnect(this, bootConnectSwitch.isChecked());
        Prefs.setBootExitNode(this, bootExitSwitch.isChecked());
        requestTileRefresh();
    }

    private void requestTileRefresh() {
        TileService.requestListeningState(this, new ComponentName(this, ExitNodeTileService.class));
    }

    private void requestAddTile() {
        if (Build.VERSION.SDK_INT < 33) return;
        StatusBarManager sbm = getSystemService(StatusBarManager.class);
        if (sbm == null) return;
        sbm.requestAddTileService(
                new ComponentName(this, ExitNodeTileService.class),
                getString(R.string.tile_label),
                Icon.createWithResource(this, R.drawable.ic_tile_exit),
                getMainExecutor(),
                result -> {
                    String msg = (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED
                            || result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
                            ? "磁贴已就绪"
                            : "请在控制中心编辑页手动添加 Exit Node 磁贴";
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                }
        );
    }

    private void updateStatusText() {
        boolean perm = TailscaleNotificationListener.isPermissionGranted(this);
        String syncState = perm ? "实时同步已开启" : "未开启通知同步（按本地记忆状态）";
        String current = Prefs.isActive(this)
                ? ("已开启 (" + (Prefs.getObservedNode(this).isEmpty() ? Prefs.getExitNode(this) : Prefs.getObservedNode(this)) + ")")
                : "None";
        statusView.setText("当前状态：" + current + "\n同步模式：" + syncState);
    }

    private Switch makeSwitch(String label, boolean checked) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setChecked(checked);
        sw.setPadding(0, dp(10), 0, dp(10));
        return sw;
    }

    private Button makeButton(String text, android.view.View.OnClickListener onClick) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setOnClickListener(onClick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        btn.setLayoutParams(lp);
        return btn;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
