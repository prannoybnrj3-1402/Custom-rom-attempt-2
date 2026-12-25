# OS-8A Shell v2.0 — Redmi 8A Build & Setup Guide

Target: Xiaomi Redmi 8A (`olive`), Snapdragon 439, 2-3 GB RAM, 720x1520 IPS LCD.
Package: `com.os8a.launcher`

## What's inside v2.0 (zero extra libraries, zero root)
- **CLI Home Shell**: Pinned ASCII quick grid, app aliases, inline calculator (`= 12*8`).
- **Live Notification Inbox**: Opt-in monochrome feed via Android `NotificationListenerService`.
- **Quick Control Panel**: Flashlight torch, media volume, brightness slider, ringer cycle, media keys, system panels.
- **Built-in Monochrome Micro-Apps**: Offline Notes, Tasks checklist, Calculator, Focus Timer with vibration.
- **On-Device OS Settings**: Switch Bone/Green/Amber palette, Compact/Normal/Large font scale, prompt symbol, RAM bar, ASCII divider, and unhide hidden apps.

## Optional On-Phone Permissions (inside OS Settings -> Permissions)
1. **Notification Access**: Lets alerts appear inside the in-shell Inbox (stays local on your phone).
2. **Modify System Settings**: Lets the Control Panel adjust screen brightness directly.

## Build via GitHub Actions (No Coding)
Push these files to GitHub, open **Actions -> Build Installable APK**, wait ~3 minutes, and download the debug APK artifact (`app-debug.apk`).

## Build & Install Locally (Optional ADB)
```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity com.os8a.launcher/.MainActivity
```

## Safe Rollback to Stock MIUI Launcher
```bash
adb shell cmd package set-home-activity com.miui.home/.launcher.Launcher
adb uninstall com.os8a.launcher
```
