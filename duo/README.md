# DualCap Duo · 开发与测试

[安装、手势与截图示例](../README.md) · [RP Duo 源码](app/src/main/)

本目录为独立 Android 工程，包名为 `dev.retrocitizen.duo`。请在仓库根目录使用 `-p duo` 指定构建目标，以免构建上游版本。

## 套壳素材

默认样式使用 RPDLShot v1.5.3 的 `assets/frame.webp`，输出 2768 × 3408 PNG。自绘样式由 DuoFrame 使用 Android Canvas 绘制黑色或灰色正面机身，输出 2880 × 3072 PNG。主屏与副屏按原比例居中显示。

## 构建

安装 JDK 17 和 Android SDK 34，配置 ANDROID_HOME。在仓库根目录执行 `gradlew.bat -p duo assembleDebug`。输出位于 duo/build/outputs/apk/debug。不同签名的调试包无法直接覆盖安装。

## 实机检查

1. 打开两块屏幕，在系统无障碍设置中开启 DualCap Duo，确认首页显示「副屏手势已就绪」。
2. 分别从副屏底边的中、左、右三区上滑，检查相册中三张图的尺寸和内容，确认没有图标残影。
3. 副屏关闭时测试主屏按钮，重新打开副屏后确认手势恢复。


## 本机调试构建

在 duo 目录运行 `./build-duo.ps1`。脚本使用本机共享的 JRE 17 和 Android Build Tools，可用 -tools 指定工具目录。需在 .local 下放置 Android 35 的 android.jar、ecj.jar 和原调试签名 duo-debug.p12，首次构建缺少签名时会生成新签名。中间文件放在 build-local，安装包放在 dist。签名文件、调试截图和中间产物不提交。仓库首页的示例图单独存放在 docs 目录。

双屏亮起并显示静态画面时，在 duo 目录执行 `./test-duo.ps1 -Serial <设备序列号> -Adb <adb.exe路径>`。默认测试 RPDLShot，自绘款加 `-Drawn`，关闭套壳测试时加 `-Plain`。脚本覆盖三个分区、左侧上滑后向右回落和回到底边取消。脚本要求副屏编号为 2 且分辨率为 1280×960、密度为 2，会在掌机相册保留四张测试图，并把副本放在 .local/tests。
