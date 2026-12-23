# Permissions and data collected

DroidPilot requests two Android permissions. Both are granted at installation, without a dialog. It does **not** request `INTERNET`. A test enforces this exact list.

| Permission | Why | What it does not allow |
|---|---|---|
| `ACCESS_NETWORK_STATE` | Read the active network and DNS configuration | Sending or receiving data |
| `QUERY_ALL_PACKAGES` | List installed apps. Without it Android returns a partial list | Reading the data of other apps, or seeing other user profiles |

AndroidX adds one internal, app-private permission (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`), which gives no access to device data.

| Information | Android API |
|---|---|
| Manufacturer, brand, model, codename, build number, fingerprint | `Build` |
| Android version, API level, security patch | `Build.VERSION` |
| Kernel version | `os.version` system property |
| Chip and supported ABIs | `Build.SOC_MANUFACTURER`, `Build.SOC_MODEL`, `Build.SUPPORTED_ABIS` |
| Cores available | `Runtime.availableProcessors()` |
| Storage | `StorageStatsManager`, volume-wide totals only |
| Memory | `ActivityManager.MemoryInfo` |
| Installed apps, versions, permissions | `PackageManager.getInstalledPackages` |
| App installer | `PackageManager.getInstallSourceInfo` |
| Battery | `ACTION_BATTERY_CHANGED` broadcast, `BatteryManager` |
| Active network, addresses, DNS | `ConnectivityManager` |

Data is kept in memory only: it is not saved, logged or transmitted. Backups are disabled.

## Not collected

- Serial number and IMEI: Android restricts them to privileged apps.
- Battery consumption per app: Android restricts it to system apps.
- Wi-Fi network name: it would require the location permission.

## GrapheneOS

- The Network toggle does not apply to DroidPilot, which does not request `INTERNET`.
- GrapheneOS can grant its own Sensors permission (`OTHER_SENSORS`) to apps by default, even when they do not request it. DroidPilot can therefore list itself with one sensitive permission granted. It reads no sensor, so this permission can be denied without losing anything.
- GrapheneOS [advises against](https://grapheneos.org/usage) trusting a computer over ADB inside the OS. Installing the APK directly on the phone avoids that.
