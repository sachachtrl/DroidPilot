# Architecture

The Android project lives in `android/`. Modules are added when a feature needs them, so the tree contains no empty placeholders.

| Module | Role | Depends on |
|---|---|---|
| `:core` | Collector contract and `Reading` type. Pure Kotlin, no Android dependency | nothing |
| `:collectors:device` | Device Inspector | `:core` |
| `:collectors:apps` | Installed apps and their permissions | `:core` |
| `:collectors:battery` | Battery state | `:core` |
| `:collectors:network` | Active network and DNS configuration | `:core` |
| `:integrations:shizuku` | Optional extended access: battery consumption per app, recent crashes | `:core` |
| `:app` | Compose UI, navigation, view models | `:core`, collectors |

## Data flow

Android APIs → `Collector<T>` → `Reading<Snapshot<T>>` → `CollectorViewModel<T>` → Compose screens. The view models belong to the activity, so the dashboard and the detail screens show the same snapshot.

## Decisions

**Every value is a `Reading`.** It is either `Available(value)` or `Unavailable(reason, detail)`. Placeholders such as `Build.UNKNOWN` become `NOT_REPORTED`, and exceptions become `RESTRICTED` or `ERROR`. Values are read independently, so one failing API does not hide the others.

**Collectors are tested without a device.** `DevicePlatform` isolates the static `Build` fields behind an interface. The other collectors run against Robolectric's simulated framework.

**A partial inventory is refused.** Without `QUERY_ALL_PACKAGES`, Android silently hides apps. The apps collector then reports itself as restricted instead of returning an incomplete list.

**Sensitive means what the device says.** A permission is sensitive when the running system classifies it as dangerous, so GrapheneOS-specific permissions follow its own classification.

**Shizuku is optional and narrow.** `DiagnosticsService` runs in a separate process with the identity of Shizuku, normally ADB. Its interface has two fixed, read-only operations and never accepts a command. The process starts for one read and is stopped right after. Authorization is checked before every read.

**Data of other users is dropped at the source.** ADB sees every Android user on the device. The privileged process keeps only system components and apps of the user who runs DroidPilot, so the rest never reaches the app.

**The app is checked on hosted emulators.** `scripts/emulator_check.py` drives the real app and the official Shizuku release on Android 16 and 17, on every pull request. It covers Shizuku missing, stopped, unauthorized, active, and stopped while in use.

**No dependency injection framework.** `DroidPilotApplication` creates the collectors.

**GrapheneOS is not detected.** The build number is shown as reported. Guessing the operating system from build strings would be unreliable; hardware attestation is a candidate for the Security Auditor.

## Not decided yet

The transport between the app and the MCP server (Phase 4). An Android app cannot expose an MCP stdio server to arbitrary external clients, so an explicit, authenticated bridge is needed. Adding it will probably require the `INTERNET` permission, and therefore a documented change to the current guarantee of no internet access.
