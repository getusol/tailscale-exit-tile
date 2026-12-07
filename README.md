# Tailscale Exit Tile

极简 Android 控制中心磁贴（Quick Settings Tile），用于一键切换官方 Tailscale 客户端的 Exit Node（如 `archlinux` ↔ `None`）。

## 特性

- **零无障碍 / 零 Root**：直接调用官方 Tailscale (`com.tailscale.ipn/.IPNReceiver`) 公开导出的 `com.tailscale.ipn.USE_EXIT_NODE` 广播接口。
- **最近任务隐身**：`MainActivity` 开启 `excludeFromRecents`（与 GKD 相同机制），上滑多任务后台不可见；附带“无痕打开 Tailscale”入口。
- **可选实时状态同步**：授予系统「通知使用权」后，监听 Tailscale 常驻状态通知，与 Tailscale 内部 Exit Node 状态 100% 同步。
- **开机自动连接（可选）**：监听 `BOOT_COMPLETED` 发送 `com.tailscale.ipn.CONNECT_VPN`，补齐部分国产 ROM（如 OriginOS）隐藏 Always-on VPN 开关的缺口。
- **极简纯 SDK 构建**：无 Gradle/AppCompat 依赖，APK 仅 ~25 KB。

## 使用 Docker 构建（无需在宿主机安装 JDK）

```bash
docker build -t tailscale-exit-tile-builder .
docker run --rm -v "$PWD:/src" tailscale-exit-tile-builder
adb install -r dist/tailscale-exit-tile.apk
```

## ADB 开启实时状态同步（可选）

```bash
adb shell cmd notification allow_listener dev.getusol.tsexittile/.TailscaleNotificationListener
```
