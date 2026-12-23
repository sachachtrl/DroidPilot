# Permissions and data collected

DroidPilot currently requests **no Android permission**. A test enforces this. AndroidX adds one internal, app-private permission (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`), which gives no access to device data.

| Information | Android API |
|---|---|
| Manufacturer, brand, model, codename, build number, fingerprint | `Build` |
| Android version, API level, security patch | `Build.VERSION` |
| Kernel version | `os.version` system property |
| Chip and supported ABIs | `Build.SOC_MANUFACTURER`, `Build.SOC_MODEL`, `Build.SUPPORTED_ABIS` |
| Cores available | `Runtime.availableProcessors()` |
| Storage | `StorageStatsManager`, volume-wide totals only |
| Memory | `ActivityManager.MemoryInfo` |

Data is kept in memory only: it is not saved, logged or transmitted. Backups are disabled.

Serial number and IMEI are not collected. Android restricts them to privileged apps.

## GrapheneOS

- The Network and Sensors toggles have no effect on the current features, which use neither.
- GrapheneOS [advises against](https://grapheneos.org/usage) trusting a computer over ADB inside the OS. Installing the APK directly on the phone avoids that.
