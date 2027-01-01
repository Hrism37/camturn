# 旋镜 · CamTurn

一个很轻的 Android 相机方向校正工具：当平板 / 折叠屏把摄像头方向认错时，用一个按钮把预览和拍下的照片旋转 90°，即可继续正常拍摄。

[![Android CI](https://github.com/Hrism37/camturn/actions/workflows/android.yml/badge.svg)](https://github.com/Hrism37/camturn/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-2ea44f.svg)](LICENSE)

## 特性

- **只做一件事**：实时预览 + 手动旋转 90° / 180° / 270°，预览和照片一起校正。
- **照片方向正确**：CameraX `targetRotation` 同时作用于预览与 `ImageCapture`，保存到系统相册 `Pictures/CamTurn`。
- **前后摄像头切换**，右下角实时显示最近拍摄缩略图，点一下即可查看。
- **可选系统级方向锁定**：如果你安装了 [Shizuku](https://shizuku.rikka.app/)，可以让整个平板的显示方向也锁定，适合系统本身把横竖屏认错的情况。**不授权 Shizuku 也能使用相机校正。**
- **轻量**：只依赖 CameraX、Compose 和可选的 Shizuku API；没有网络权限，没有统计，没有账号。
- **Material 3**：深 / 浅色跟随系统；手机竖屏底部控制条，宽屏 / 平板自动切换为左预览、右控制面板。
- **可访问**：所有主要点击目标至少 48dp，颜色使用 Material 3 语义角色，关键控件带状态描述。
- **云端构建**：不在本机编译，GitHub Actions 构建 APK；每天北京时间 02:00 也会自动重新构建一次。

## 下载 APK

三种方式，任选：

1. **Release（推荐）**：打开 [Releases](https://github.com/Hrism37/camturn/releases)，下载 `CamTurn-1.0.0-debug.apk`。
2. **Actions 产物**：打开 [Android CI](https://github.com/Hrism37/camturn/actions/workflows/android.yml)，选择最新一次运行，在 Artifacts 里下载 `CamTurn-debug-apk`。
3. **手动触发**：在 Actions 页面点 `Run workflow`，等待构建完成后下载产物。

> 当前 CI 构建的是 **debug APK**，使用 Android 调试签名，可以直接侧载安装；正式发布到应用商店前应换成自己的 release 签名。

安装：

```bash
adb install CamTurn-1.0.0-debug.apk
```

## 使用

1. 首次打开时允许相机权限。
2. 看预览方向是否正常。如果不正常，点 **「旋转 90°」**，每点一次顺时针转 90°，循环 4 个方向。左上角会显示当前校正角度。
3. 点中间的圆形快门拍照；照片自动按校正后的方向保存。点「查看」或左下角缩略图打开相册。
4. 右侧/底部 **「系统方向」**：
   - 只需要修相机预览和照片 → **不用管它**。
   - 系统整个屏幕方向也认错时 → 点进去，用 Shizuku 锁定显示方向；使用完点「恢复原方向设置」。

## 系统方向与 Shizuku

Shizuku 模式**不会修改相机传感器方向**，只通过 shell 命令锁定整个平板的显示旋转：

```sh
settings put system accelerometer_rotation 0
settings put system user_rotation <0|1|2|3>
```

第一次锁定时会保存原来的 `accelerometer_rotation` 和 `user_rotation` 值，点「恢复原方向设置」时写回并删除保存的标记。锁定是系统级设置，**退出旋镜后仍然生效，请记得恢复**。

Shizuku 状态面板会如实显示：未安装 / 未连接 / 未授权 / 版本旧 / 已连接。安装并启动 Shizuku 后，回到面板点「刷新连接状态」。

## 为什么这样做

Android 相机的预览方向和照片 EXIF 方向是两套东西。CameraX 的 `Preview` 和 `ImageCapture` 都提供 `setTargetRotation()`；在系统给出的显示方向之上加一个用户可控的 0/90/180/270 偏移，再同时设置给预览和拍照用例，就能让“看到的”和“拍到的”一致。系统显示旋转则交给可选的 Shizuku，避免让一个相机小工具去索取不必要的系统权限。

更完整的设计说明（排版、颜色、交互、可访问性、动效决策）见 **[docs/design.md](docs/design.md)**。

## 隐私

- 没有 `INTERNET` 权限；应用不联网。
- 照片只保存在本机系统相册的 `Pictures/CamTurn`。
- 临时照片在保存后删除；保存失败也会清理临时文件。
- 只有可选系统方向功能会通过 Shizuku 执行系统设置命令。

## 从源码构建

环境：JDK 17、Android SDK（compileSdk 36）、Gradle 8.14.3。

```bash
gradle :app:assembleDebug
```

版本基线：

| 组件 | 版本 |
| --- | --- |
| Android Gradle Plugin | 8.13.2 |
| Kotlin | 2.2.21 |
| Compose BOM | 2025.12.01 |
| CameraX | 1.5.3 |
| Shizuku API / Provider | 13.1.5 |
| JDK | 17 |
| minSdk / targetSdk | 29 / 36 |

CI 使用 `gradle/actions/setup-gradle@v4` 提供 Gradle 8.14.3，因此仓库里不需要提交 wrapper 二进制文件。

## 目录结构

```text
CamTurn/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/hrism37/camturn/
│       │   ├── MainActivity.kt
│       │   ├── photo/PhotoStore.kt
│       │   ├── system/SystemRotationViewModel.kt
│       │   └── ui/
│       │       ├── CameraPreview.kt
│       │       ├── CamTurnApp.kt
│       │       ├── SystemRotationSheet.kt
│       │       └── Theme.kt
│       └── res/
├── docs/design.md
├── .github/workflows/android.yml
├── LICENSE
└── README.md
```

## 已知限制

- 方向校正是**手动**的：应用不会自动判断摄像头是否装反；这正是它存在的意义——你自己转到看起来正确的方向。
- Shizuku 锁定的是系统显示方向；在部分定制 ROM 上，`settings` 命令可能被拒绝或被系统覆盖，此时面板会如实报错。
- Shizuku 的锁定不会在卸载应用时自动撤销；卸载前请先点「恢复原方向设置」。
- 部分前摄在预览时会自动镜像，这是相机/系统行为，不影响照片方向。
- 当前只构建 debug APK；release 签名需要自己配置。

## License

[MIT](LICENSE) © 2027 Hrism37

## 致谢

- [Android CameraX](https://developer.android.com/training/camerax)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Shizuku](https://github.com/RikkaApps/Shizuku) by Rikka
- 设计参考：Material Design 3、Refactoring UI、Apple Design 与 Emil Kowalski 的交互细节原则
