# KDE Connect APK Install Plugin — Desktop Side

## Components

### C++ Plugin (kdeconnect_apkinstall)

A KDE Connect daemon plugin that sends APK files and queries to the Android side.

To integrate into a KDE Connect build:
1. Copy `apkinstallplugin.{h,cpp}`, `kdeconnect_apkinstall.json`, and
   `CMakeLists.txt` into `kdeconnect-kde/plugins/apkinstall/`
2. Add `add_subdirectory(apkinstall)` to `plugins/CMakeLists.txt`
3. Rebuild kdeconnect-kde

### CLI Tool (kdeconnect-apkinstall)

Standalone bash script that talks to the plugin via D-Bus, with ADB fallback.

```bash
# List connected devices
kdeconnect-apkinstall devices

# Send APK via plugin (requires Android-side plugin)
kdeconnect-apkinstall send "My Phone" ./app.apk

# Fallback: install via ADB wireless
kdeconnect-apkinstall adb-send ./app.apk

# Query if package is installed
kdeconnect-apkinstall query "My Phone" com.example.app

# List installed packages
kdeconnect-apkinstall list "My Phone"
```

## D-Bus Interface

Service: `org.kde.kdeconnect`
Path: `/modules/kdeconnect/devices/<id>/apkinstall`
Interface: `org.kde.kdeconnect.device.apkinstall`

Methods:
- `sendApk(string filePath)` — push APK to device
- `queryPackage(string packageName)` — check if installed
- `listPackages()` — list user packages

Signals:
- `apkInstallStatus(string status, string filename)`
- `apkInstallError(string error)`
- `packageQueryResult(string packageName, bool installed)`
- `packageListResult(array<string> packages)`
