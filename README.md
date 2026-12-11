# USB 安装自动确认

[简体中文](README.md) | [English](README.en.md)

一个用于 Android 真机开发的小工具：在小米设备上通过 ADB 或 Android Studio 安装应用时，自动点击“USB安装提示”中的“继续安装”。

开启无障碍服务后即可使用，无需逐次手动确认，也无需保持应用页面打开。

## 功能

- 自动确认所有应用的 USB 安装提示，不需要配置应用名单。
- 页面只有服务状态和无障碍设置入口。
- 无需 Root，不联网，不保存安装记录或统计次数。
- 根据无障碍事件执行检查，没有常驻轮询。

## 支持范围

Android 14 及以上，目前在小米澎湃 OS 4、Android 17 上验证通过。

适配的是小米手机管家弹出的中文“USB安装提示”。其他品牌、系统版本或语言尚未验证，系统更新后也可能需要调整匹配规则。

普通 APK 安装页面和其他权限弹窗不在处理范围内。

## 使用

1. 构建并安装 APK。
2. 打开“USB 安装自动确认”，点击“打开无障碍设置”。
3. 在系统设置中开启同名服务。
4. 回到 Android Studio 或终端，正常安装应用。

服务开启期间，所有匹配的 USB 安装请求都会自动同意。需要停用时，在系统无障碍设置中关闭服务，或卸载本应用。

## 构建

使用 Android Studio 打开项目，安装 Android SDK 36，并配置 JDK 17 或以上版本。

macOS / Linux：

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Windows：

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

生成的 APK 位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

通过终端安装：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 实现方式

`InstallService` 接收无障碍事件，读取小米手机管家 `com.miui.securitycenter` 的窗口；`PopupRule` 检查以下条件：

| 节点 | 匹配条件 |
| --- | --- |
| 标题 | USB安装提示 |
| 说明 | 正在通过USB安装此应用，是否继续？ |
| 按钮 | ID 为 `android:id/button2`，文本为“继续安装”，可见、已启用且可点击 |

点击前重新读取窗口、复核规则，再执行节点的 `ACTION_CLICK`。应用名称不参与匹配，不使用固定坐标，也不点击“拒绝”按钮或“拒绝后下次安装不再提示”选项。

单元测试覆盖不同应用名称、缺失名称节点、其他窗口和权限文本、不可用按钮及重复节点。

## 常见问题

**无障碍服务无法开启**

如果系统提示“受限制的设置”，在应用信息页面允许受限制设置后重试。具体入口因系统版本而异。

**服务已开启，但没有自动确认**

确认设备显示的是上述中文 USB 安装提示。系统版本或语言不同，可能导致节点 ID 或文本不匹配。

可以查看运行日志：

```bash
adb logcat -s UsbInstallAutoConfirm:I
```

`usb_install action_click=true` 表示系统接受了点击请求；安装是否成功，仍以 ADB 的结果为准。

**安装时出现 `INSTALL_FAILED_TEST_ONLY`**

对于标记为 test-only 的调试 APK，安装命令需要加 `-t`：

```bash
adb install -r -t path/to/app.apk
```

**同时运行 UI 自动化时，服务暂时断开**

`uiautomator dump` 等 UiAutomation 操作默认可能暂时抑制其他无障碍服务。验证自动确认时不要同步执行这类操作；查看屏幕可使用 `adb exec-out screencap -p`。

**系统限制后台运行**

可先在系统设置中调整本应用的电池限制。如需加入 Android 待机白名单：

```bash
adb shell cmd deviceidle whitelist +com.gujin.usbinstallautoconfirm
```

撤回：

```bash
adb shell cmd deviceidle whitelist -com.gujin.usbinstallautoconfirm
```

设备连接多于一台时，在命令中使用 `adb -s <设备序列号>` 指定目标设备。
