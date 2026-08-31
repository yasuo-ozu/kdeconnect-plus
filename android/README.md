# KDE Connect APK Install Plugin — Android Side

## Integration

Drop the `apkinstall` directory into the KDE Connect Android source tree:

```
src/main/java/org/kde/kdeconnect/plugins/apkinstall/
```

The `@LoadablePlugin` annotation auto-registers via compile-time class indexing
(ksp). No manual registration needed.

## Build

Clone and build KDE Connect Android with this plugin added:

```bash
git clone https://invent.kde.org/network/kdeconnect-android.git
cp -r src/main/java/org/kde/kdeconnect/plugins/apkinstall \
      kdeconnect-android/src/main/java/org/kde/kdeconnect/plugins/
cd kdeconnect-android
./gradlew assembleDebug
```

## Permissions

On first use, the plugin prompts the user to enable "Install unknown apps"
for KDE Connect in Android Settings.

## Protocol

Packet types:
- `kdeconnect.apkinstall` — desktop→phone: APK binary payload
- `kdeconnect.apkinstall.request` — desktop→phone: query/list commands
- `kdeconnect.apkinstall.response` — phone→desktop: status/error/query results
