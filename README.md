# kdeconnect-apkinstall

A KDE Connect plugin for sending and installing APK files from a Linux desktop
to a connected Android device. Implements both sides of the protocol.

## Architecture

```
┌─────────────────────┐                    ┌──────────────────────┐
│   Desktop (Linux)   │    KDE Connect     │   Android Device     │
│                     │    encrypted LAN   │                      │
│  CLI / D-Bus  ──────┼──────────────────▶ │  ApkInstallPlugin    │
│                     │  kdeconnect.       │    │                  │
│  apkinstallplugin   │  apkinstall        │    ├─ receive APK    │
│  (C++ daemon plugin)│  ◀─────────────────┼────┤  trigger install│
│                     │  kdeconnect.       │    └─ report status  │
│                     │  apkinstall.       │                      │
│  ADB fallback ──────┼──(wireless ADB)──▶ │  adb install         │
└─────────────────────┘                    └──────────────────────┘
```

## Packet Types

| Type | Direction | Purpose |
|------|-----------|---------|
| `kdeconnect.apkinstall` | desktop→phone | APK binary with file payload |
| `kdeconnect.apkinstall.request` | desktop→phone | query/list commands |
| `kdeconnect.apkinstall.response` | phone→desktop | status, errors, query results |

## Usage Modes

### Mode 1: Full Plugin (both sides patched)

Requires building custom KDE Connect on both desktop and Android with the
plugin source integrated. Transfers happen over KDE Connect's encrypted
local network channel.

### Mode 2: CLI + ADB fallback (no patching needed)

Uses `kdeconnect-apkinstall adb-send` which installs via ADB wireless
debugging. Only requires `android-tools` on the desktop and enabling
Wireless Debugging on the phone.

## Files

- `android/` — Android plugin (Kotlin) for KDE Connect fork
- `desktop/` — Desktop plugin (C++) + CLI tool (bash)
- `default.nix` — Nix package derivation
