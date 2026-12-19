# DualCap Duo

为 **Retroid Pocket Duo** 设计的双屏截图工具。在下屏底边上滑，松手即可截取上屏、下屏或两块屏幕。双屏截图可自动嵌入黑色 RP Duo 机身，也可以保留原始像素上下拼接。

[下载最新版 APK](https://github.com/retro-citizen/DualCap-duo/releases/latest) · [版本记录](https://github.com/retro-citizen/DualCap-duo/releases) · [构建与实机测试](duo/README.md)

<p align="center">
  <img src="docs/duo-preview.png" width="520" alt="RP Duo 实机套壳截图，上屏为 DualCap Duo 设置，下屏为掌机桌面">
</p>

## 第一次截图

1. 打开 [Releases](https://github.com/retro-citizen/DualCap-duo/releases/latest)，从 Assets 下载 `.apk` 文件并安装。最低系统版本为 Android 13，已在 Retroid Pocket Duo 双屏实机验证。
2. 点亮两块屏幕，打开 DualCap Duo，点击「打开无障碍设置」，找到并开启 **DualCap Duo**。
3. 回到应用，确认显示「副屏手势已就绪」。从下屏底边中间向上滑，看到绿色图标后松手。
4. 打开系统相册，或在文件管理器中查看 `Pictures/DualCap/`。截图以 PNG 格式保存在本机。

## 手势

下屏底部有一条 **24 dp 高的透明手势区**，平时没有横条。按起点横向三等分，从屏幕最下沿向上滑约 40 dp 即可触发。

| 起滑位置 | 图标 | 松手后保存 |
| --- | --- | --- |
| 左侧 | 蓝紫色 | 主屏（上屏） |
| 中间 | 绿色 | 双屏套壳或上下拼接 |
| 右侧 | 黄色 | 副屏（下屏） |

上滑触发后会锁定起始区域。想取消时，把手指滑回底边再松开。也可以从底边水平左滑截主屏、右滑截副屏。

在应用内点击截图按钮时，应用会先退到后台，约 1 秒后截图。

## 双屏保存方式

首页的「双屏截图套壳」开关同时控制手势和按钮，选择会保存在本机。单屏截图不受影响。

| 模式 | 横屏实测尺寸 | 画面布局 |
| --- | --- | --- |
| 双屏套壳（默认） | 2560 × 2560 | 两张截图分别按透视嵌入黑色 RP Duo 的上下屏 |
| 双屏拼接 | 1920 × 2040 | 主屏在上，副屏居中放在下方，左右补黑 |
| 仅主屏 | 1920 × 1080 | 主屏原图 |
| 仅副屏 | 1280 × 960 | 副屏原图 |

需要放大查看游戏文字或保留原始像素时，建议关闭套壳。两块屏幕依次采集，两次请求至少间隔 360 毫秒，快速运动的画面可能不同步。

## 常见问题

- **上滑没有反应**　确认下屏亮起，并从最底边起滑。若首页提示「手势不可用」，可先用应用内按钮截图，再到无障碍设置重新开启服务。
- **截图出现黑屏**　受系统保护的画面可能无法截取。可切换到桌面测试。
- **安装时提示签名冲突**　覆盖安装要求签名一致。自行编译的调试包可能使用不同证书。应用包名为 `dev.retrocitizen.duo`。

## 权限与素材

应用使用 Android 无障碍服务接收底边手势并按需截图，未申请读取窗口节点或联网权限。机身合成在设备本地完成。

基于 [Maditer/DualCap](https://github.com/Maditer/DualCap) 开发，沿用原版的分区上滑交互和图标。RP Duo 版本源码位于 [duo/](duo/)，[app/](app/) 保留上游工程。机身素材来自 [Retroid 官方产品页](https://www.goretroid.com/products/retroid-pocket-duo-handheld)，图片归原权利人所有。
