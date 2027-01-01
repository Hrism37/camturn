# 旋镜 · CamTurn

一个很轻的 Android 显示方向工具：当平板或折叠屏把横竖方向认错时，借助 [Shizuku](https://shizuku.rikka.app/) 把系统显示方向临时锁定为 0° / 90° / 180° / 270°，并提供一个可拖动的悬浮窗，方便在其它应用上方切换。

[![Android CI](https://github.com/Hrism37/camturn/actions/workflows/android.yml/badge.svg)](https://github.com/Hrism37/camturn/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-2ea44f.svg)](LICENSE)

## 先说清楚：它改的是“显示方向”，不是其它应用的相机

- **本应用不申请相机权限，不打开相机，不预览、不拍照、不录屏。**所以它不会占用摄像头，其它应用可以正常调用相机。
- Shizuku 能做到的是修改系统显示方向设置：

  ```sh
  settings put system accelerometer_rotation 0
  settings put system user_rotation <0|1|2|3>
  ```

- **它不能修改其它应用的相机传感器方向，也不能修改相机服务或其它应用的画面管线。**其它应用调用相机时看到的画面，是否跟着改变方向，取决于那个应用是否按系统显示方向来布局和旋转相机预览。
  - 跟随系统显示方向的应用（不少系统相机、部分视频/扫码应用）通常会一起变。
  - 自己固定相机方向、自己做旋转或使用特定相机 API 的应用，**可能完全不变，也可能只转界面不转画面**。
  - 因此不能保证“在旋镜里转 90°，其它应用看到的相机图像就一定正了”。如果你的平板把摄像头方向识别错了，最可靠的做法是修平板系统/相机固件，或使用支持手动旋转画面的相机应用；本应用提供的是系统显示方向这一层控制。

## 特性

- **不碰相机权限**：Manifest 中没有 `CAMERA`，不会占用相机；没有预览页面。
- **显示方向锁定**：0° / 90° / 180° / 270° 四个方向，一键恢复系统自动旋转。
- **悬浮窗控制面板**：授予“显示在其他应用上层”后可开启；面板可拖动、可关闭，带常驻通知；不遮挡时不会挡住其它应用操作。
- **状态透明**：Shizuku 未安装 / 未运行 / 未授权 / 版本旧 / 已连接，每种状态都有说明和对应动作；Shizuku 执行失败会显示真实错误，不伪装成功。
- **轻量**：APK 约 2.6 MB。只依赖 Shizuku API 与 Provider，不使用 CameraX、Compose 或 AndroidX UI；没有网络权限、没有统计、没有账号、没有广告。
- **界面**：暖色 Material 3 风格语义色，跟随系统深 / 浅色主题；一屏一个主操作「旋转 90°」；触控目标至少 48dp；支持较大字号时按钮自动纵向排列。
- **云端构建**：不在本机编译。GitHub Actions 构建 debug APK；每天北京时间 02:00 自动重新构建一次，也支持手动触发和打 `v*` 标签自动发布 Release。

## 下载 APK

当前版本：**v1.1.0**。

1. **Release（推荐）**：[下载 CamTurn-1.1.0-debug.apk](https://github.com/Hrism37/camturn/releases/download/v1.1.0/CamTurn-1.1.0-debug.apk)（约 2.6 MB）。
2. **Actions 产物**：打开 [Android CI](https://github.com/Hrism37/camturn/actions/workflows/android.yml)，选择最新一次运行，在 Artifacts 中下载 `CamTurn-debug-apk`。
3. **手动构建**：在 Actions 页面点 `Run workflow`，等待完成后下载产物。

> CI 构建的是 **debug APK**，使用 Android 调试签名，可直接侧载安装。正式分发前请换成自己的 release 签名。

```bash
adb install CamTurn-1.1.0-debug.apk
```

系统要求：Android 10（API 29）及以上。

## 使用

### 1. 准备 Shizuku

1. 安装并启动 [Shizuku](https://shizuku.rikka.app/)。首次使用按 Shizuku 的引导通过无线调试或电脑 ADB 启动服务。
2. 打开旋镜，在 **Shizuku** 卡片点「允许 Shizuku 权限」，在 Shizuku 弹窗中允许。
3. 状态变成「已连接」后，「旋转 90°」和「恢复自动旋转」才可用。

### 2. 锁定时旋转显示方向

- 点 **「旋转 90°」**：按当前方向顺次切到下一个方向（每点一次 +90°，循环 0→90→180→270→0）。
- 点 **「恢复自动旋转」**：把 `accelerometer_rotation` 写回 1，交还给系统自动旋转。
- 方向锁定是系统设置，**退出旋镜或重启后仍可能保持**；用完请恢复自动旋转。卸载应用不会自动恢复。

### 3. 开启悬浮窗

1. 在 **悬浮窗** 卡片点「授予悬浮窗权限」，在系统页面允许“显示在其他应用上层”，然后返回旋镜。
2. 点 **「开启悬浮窗」**。Android 13 及以上首次会询问通知权限；允许后通知栏会出现“旋镜悬浮窗”常驻通知（拒绝通知权限不影响悬浮窗本身）。
3. 悬浮窗面板：
   - 拖动顶部手柄移动面板，位置被限制在屏幕内；
   - 点 `0°` / `90°` / `180°` / `270°` 直接锁定对应方向；
   - 点「恢复自动旋转」解除锁定；已处于自动旋转时按钮为禁用状态；
   - 点右上角 × 关闭悬浮窗（不会自动恢复自动旋转）；
   - 也可以从通知的「关闭」动作停止悬浮窗。
4. 未授权 Shizuku 时面板会禁用所有方向按钮并显示原因，不会静默失败。

## 已知限制

- 如前所述，**只控制系统显示方向，不修改其它应用的相机传感器或相机预览管线**；无法保证所有应用调用相机时都得到“转正”的画面。
- 小部分定制 ROM 可能拒绝 `settings` 写入或随后被系统覆盖；此时应用会显示“设置失败：…”，但如果你看到“已锁定”而屏幕未变，也可能是该 ROM 或分屏/多窗口场景忽略了方向设置。
- 锁定 `accelerometer_rotation=0` 会让整个设备暂时不再自动旋转，使用后请手动恢复。
- 悬浮窗需要系统“显示在其他应用上层”权限；部分系统会限制后台悬浮窗或强制显示常驻通知。
- 悬浮窗固定宽度为 272dp，在超大字体且系统强制不缩放时可能换行拥挤；主界面会随字体大小调整按钮布局。
- 当前只构建 debug APK；release 签名需要自行配置。

## 隐私

- 不申请 `INTERNET`、`CAMERA`、存储、麦克风、定位等权限。
- Manifest 只声明：`SYSTEM_ALERT_WINDOW`（悬浮窗）、`POST_NOTIFICATIONS`（Android 13+ 常驻通知）、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`（悬浮窗前台服务）以及 Shizuku 授权权限 `moe.shizuku.manager.permission.API_V23`。
- 不采集、不上传、不保存任何相机画面或个人信息；没有相册访问，没有网络请求。
- 唯一通过 Shizuku 执行的操作是读取/写入系统显示方向相关的 `settings` 值。

## 从源码构建（云端）

本地无需编译。仓库根目录没有 Gradle wrapper 二进制，CI 通过 `gradle/actions/setup-gradle@v4` 提供 Gradle；版本基线：

| 组件 | 版本 |
| --- | --- |
| Android Gradle Plugin | 8.13.2 |
| Kotlin | 2.2.21 |
| Gradle（CI） | 8.14.3 |
| Shizuku API / Provider | 13.1.5 |
| JDK | 17 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 29（Android 10） |
| 应用版本 | 1.1.0（versionCode 2） |

本地如需自行构建（不推荐，本项目要求云端构建）：

```bash
gradle :app:assembleDebug
```

## 目录结构

```text
CamTurn/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/hrism37/camturn/
│       │   ├── MainActivity.kt          主界面：状态、角度、悬浮窗与 Shizuku 卡片
│       │   ├── OverlayService.kt        前台服务、通知、悬浮窗管理与方向命令
│       │   ├── FloatingPanel.kt         可拖动悬浮窗面板
│       │   ├── DirectionDialView.kt     方向表盘（自定义 View）
│       │   ├── RotationController.kt    Shizuku 状态、shell 命令与显示方向读写
│       │   └── Ui.kt                    语义色按钮/文字/图标等轻量工具
│       └── res/                         颜色、主题、drawable、字符串
├── docs/design.md                       设计与 UX 说明
├── .github/workflows/android.yml        云端构建与 Release
├── LICENSE
└── README.md
```

## 版本记录

- **v1.1.0**：移除相机权限、相机预览与拍照；移除 CameraX / Compose；改为纯系统显示方向锁定，新增悬浮窗控制面板，重做亮/暗主题界面与无障碍细节；CI 产物名跟随 `versionName`。
- **v1.0.0**：相机预览 + 手动旋转矫正 + Shizuku 系统方向锁定（旧版，已被 v1.1.0 替换）。

## 设计说明

完整的设计取舍、颜色、排版、交互、状态与可访问性说明见 **[docs/design.md](docs/design.md)**。

## 致谢

- [Shizuku](https://github.com/RikkaApps/Shizuku) by Rikka
- 界面与交互设计参考：`android-app-design`、`material-design-3-ui`、`refactoring-ui`、`apple-design`、`emil-design-eng`
- Material 3 设计理念（本应用用原生 View 自行实现轻量样式，不引入 Compose / Material 组件库）

## License

[MIT](LICENSE) © 2027 Hrism37
