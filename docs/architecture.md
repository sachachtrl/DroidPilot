# Architecture

The Android project lives in `android/`. Modules are added when a feature needs them, so the tree contains no empty placeholders.

| Module | Role | Depends on |
|---|---|---|
| `:core` | Collector contract and `Reading` type. Pure Kotlin, no Android dependency | nothing |
| `:collectors:device` | Device Inspector | `:core` |
| `:app` | Compose UI, navigation, view models | `:core`, collectors |

## Data flow

`DevicePlatform` (raw Android APIs) → `DeviceCollector` → `Reading<Snapshot<DeviceInfo>>` → `DeviceViewModel` → Compose screens.

## Decisions

**Every value is a `Reading`.** It is either `Available(value)` or `Unavailable(reason, detail)`. Placeholders such as `Build.UNKNOWN` become `NOT_REPORTED`, and exceptions become `RESTRICTED` or `ERROR`. Values are read independently, so one failing API does not hide the others.

**Raw APIs sit behind an interface.** `DevicePlatform` makes the collector's error handling testable on the JVM.

**No dependency injection framework.** `DroidPilotApplication` creates the single collector.

**GrapheneOS is not detected.** The build number is shown as reported. Guessing the operating system from build strings would be unreliable; hardware attestation is a candidate for the Security Auditor.

## Not decided yet

The transport between the app and the MCP server (Phase 4). An Android app cannot expose an MCP stdio server to arbitrary external clients, so an explicit, authenticated bridge is needed. Adding it will probably require the `INTERNET` permission, and therefore a documented change to the current no-permission guarantee.
