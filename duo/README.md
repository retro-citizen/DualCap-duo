# DualCap Duo

Retroid Pocket Duo 专用版本，基于 Maditer/DualCap 的副屏识别逻辑，在独立工程中实现截图和手势。保留上游 app 工程。此版本不包含 AYN Thor 外壳及副屏回桌面功能。

## 使用

在系统无障碍设置里开启 DualCap Duo。服务只请求截图能力，不读取窗口节点。副屏底部绿色短条上滑截双屏，左滑截主屏，右滑截副屏。也可在应用内点按钮，应用会退到后台再截图。

保存成功时副屏短条闪白，图片写入 Pictures/DualCap。横屏时主屏 1920×1080，副屏 1280×960，双屏 PNG 预期 1920×2040，副屏左右补黑。两屏依次拍摄，间隔至少 360 毫秒，动态画面会有时间差。受保护的画面可能无法截取。

## 构建

安装 JDK 17 和 Android SDK 34，配置 ANDROID_HOME。在仓库根目录执行 `gradlew.bat -p duo assembleDebug`。输出位于 duo/build/outputs/apk/debug。不同签名的调试包无法直接覆盖安装。

## 实机检查

1. 打开两块屏幕并确认首页显示副屏手势已就绪。
2. 开启服务后，分别从短条上滑、左滑和右滑，检查相册中三张图的尺寸和内容，确认没有短条残影。
3. 副屏关闭时测试主屏按钮，重新打开副屏后确认短条恢复。


## 本机调试构建

在 duo 目录运行 `./build-duo.ps1`。脚本使用本机共享的 JRE 17 和 Android Build Tools，可用 -tools 指定工具目录。需在 .local 下放置 Android 35 的 android.jar、ecj.jar 和原调试签名 duo-debug.p12，首次构建缺少签名时会生成新签名。中间文件放在 build-local，安装包放在 dist。签名、调试截图和构建产物不提交。

双屏亮起并显示静态画面时，在 duo 目录执行 `./test-duo.ps1 -Serial <设备序列号> -Adb <adb.exe路径>`。脚本要求副屏编号为 2 且短条在默认位置，会在掌机相册保留三张测试图，并把副本放在 .local/tests。
