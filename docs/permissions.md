# Permissions and data collected

DroidPilot requests two Android permissions. Both are granted at installation, without a dialog. It does **not** request `INTERNET`. A test enforces this exact list.

| Permission | Why | What it does not allow |
|---|---|---|
| `ACCESS_NETWORK_STATE` | Read the active network and DNS configuration | Sending or receiving data |
| `QUERY_ALL_PACKAGES` | List installed apps. Without it Android returns a partial list | Reading the data of other apps, or seeing other user profiles |

The Shizuku library adds `moe.shizuku.manager.permission.API_V23`. It has no effect unless Shizuku is installed and you allow DroidPilot in it.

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
| Developer options, USB debugging | `Settings.Global`. Android 17 answers "off" to apps even when they are on, so DroidPilot reports them as restricted |
| Screen lock set or not | `KeyguardManager.isDeviceSecure` |
| Storage encryption | `DevicePolicyManager.getStorageEncryptionStatus` |

Data is kept in memory: it is not logged or transmitted, and it is saved only when you export a report. Backups are disabled.

## Extended access with Shizuku

Optional, and off until you allow it. It adds two readings:

| Information | Source |
|---|---|
| Battery consumption per app | `dumpsys batterystats --checkin` |
| Recent crashes: time, process, exception or signal | `logcat` crash buffer |

A crash message is written by the app that crashed and can contain personal data. It leaves the app only if you include crashes in a report.

Before enabling it:

- Without root, Shizuku is started through Android debugging, which gives broad access to the **whole device**, including other user profiles. DroidPilot ignores apps of other profiles, but debugging itself does not.
- GrapheneOS advises against trusting a computer over ADB inside the OS.
- On Android 17, Shizuku 13.6.0 does not detect apps that were already open: close DroidPilot completely and reopen it. Some users also [report](https://github.com/RikkaApps/Shizuku/issues/2800) that Shizuku services fail to start on certain Android 17 devices. DroidPilot then shows that the reading failed.

## Reports for AI agents

A report is a JSON file that you create and save where you want, through the system file picker. This needs no permission.

- You choose the sections. What you leave out is not collected for the report.
- IP addresses, DNS servers, consumption per app and crashes are left out by default.
- The preview shows the exact content of the file.
- The file is not encrypted. Anyone who can open it can read it, and it stays where you saved it until you delete it.
- An AI agent that reads the report may send it to its provider. The list of installed apps alone can reveal a lot about you.

## Not collected

- Serial number and IMEI: Android restricts them to privileged apps.
- Wi-Fi network name: it would require the location permission.

## GrapheneOS

- The Network toggle does not apply to DroidPilot, which does not request `INTERNET`.
- GrapheneOS can grant its own Sensors permission (`OTHER_SENSORS`) to apps by default, even when they do not request it. DroidPilot can therefore list itself with one sensitive permission granted. It reads no sensor, so this permission can be denied without losing anything.
- GrapheneOS [advises against](https://grapheneos.org/usage) trusting a computer over ADB inside the OS. Installing the APK directly on the phone avoids that.
