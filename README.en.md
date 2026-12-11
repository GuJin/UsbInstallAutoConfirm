# USB Install Auto Confirm

[简体中文](README.md) | [English](README.en.md)

A small Android development utility that automatically taps “继续安装” (Continue installation) in Xiaomi's “USB安装提示” (USB installation prompt) when installing apps through ADB or Android Studio.

Enable its accessibility service once, then continue your usual development workflow. The app does not need to remain on screen.

## Features

- Automatically confirms USB installation prompts for all apps, with no app allowlist to configure.
- A minimal screen with service status and a shortcut to accessibility settings.
- No root required, no network access, no installation history or counters.
- Checks run in response to accessibility events, without continuous polling.

## Compatibility

Requires Android 14 or later. Tested on Xiaomi HyperOS 4 running Android 17.

The current rules match the **Chinese-language USB installation prompt** displayed by Xiaomi Security (`com.miui.securitycenter`). Other manufacturers, system versions, and dialog languages have not been verified. System updates may require changes to the matching rules.

Standard APK installation screens and other permission dialogs are outside the supported scope.

## Usage

1. Build and install the APK.
2. Open “USB 安装自动确认” and tap “打开无障碍设置” (Open accessibility settings).
3. Enable the accessibility service with the same name in system settings.
4. Return to Android Studio or your terminal and install apps as usual.

While the service is enabled, every matching USB installation request is automatically accepted. To stop it, disable the service in accessibility settings or uninstall the app.

## Build

Open the project in Android Studio, install Android SDK 36, and configure JDK 17 or later.

macOS / Linux:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Windows:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

The generated APK is located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it from the terminal:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## How it works

`InstallService` receives accessibility events and reads windows belonging to Xiaomi Security (`com.miui.securitycenter`). `PopupRule` checks the following conditions:

| Node | Required match |
| --- | --- |
| Title | USB安装提示 |
| Description | 正在通过USB安装此应用，是否继续？ |
| Button | ID `android:id/button2`, text “继续安装”, visible, enabled, and clickable |

Before clicking, the service reads the window again, rechecks the rules, and performs the node's `ACTION_CLICK`. App names do not affect matching. It does not use fixed screen coordinates, tap “拒绝” (Reject), or select “拒绝后下次安装不再提示” (Do not prompt again after rejecting).

Unit tests cover different app names, missing name nodes, other windows and permission text, unavailable buttons, and duplicate nodes.

## Troubleshooting

**The accessibility service cannot be enabled**

If Android reports “Restricted settings”, allow restricted settings from the app's information page and try again. The exact location depends on the system version.

**The service is enabled, but installation is not confirmed automatically**

Check that the device displays the Chinese USB installation prompt described above. Different system versions or languages may change node IDs or text.

Inspect the runtime logs:

```bash
adb logcat -s UsbInstallAutoConfirm:I
```

`usb_install action_click=true` means Android accepted the click request. Check ADB's result to determine whether installation succeeded.

**Installation fails with `INSTALL_FAILED_TEST_ONLY`**

Add `-t` when installing a debug APK marked as test-only:

```bash
adb install -r -t path/to/app.apk
```

**The service temporarily disconnects during UI automation**

UiAutomation operations such as `uiautomator dump` may temporarily suppress other accessibility services by default. Avoid running them while testing automatic confirmation. To inspect the screen, use `adb exec-out screencap -p`.

**The system restricts background execution**

First adjust the app's battery restrictions in system settings. If needed, add it to Android's device idle allowlist:

```bash
adb shell cmd deviceidle whitelist +com.gujin.usbinstallautoconfirm
```

To remove it:

```bash
adb shell cmd deviceidle whitelist -com.gujin.usbinstallautoconfirm
```

If multiple devices are connected, use `adb -s <device-serial>` to select the target device.
