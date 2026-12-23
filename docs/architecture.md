# Architecture

The Android project lives in `android/`, and the MCP server in `mcp-server/`. They share only the report format. Modules are added when a feature needs them, so the tree contains no empty placeholders.

| Module | Role | Depends on |
|---|---|---|
| `:core` | Collector contract and `Reading` type. Pure Kotlin, no Android dependency | nothing |
| `:collectors:device` | Device Inspector | `:core` |
| `:collectors:apps` | Installed apps and their permissions | `:core` |
| `:collectors:battery` | Battery state | `:core` |
| `:collectors:network` | Active network and DNS configuration | `:core` |
| `:collectors:security` | Screen lock, encryption, debugging settings | `:core` |
| `:integrations:shizuku` | Optional extended access: battery consumption per app, recent crashes | `:core` |
| `:report` | Report for AI agents, as JSON | `:core`, collectors, `:integrations:shizuku` |
| `:app` | Compose UI, navigation, view models | all of the above |

## Data flow

Android APIs → `Collector<T>` → `Reading<Snapshot<T>>` → `CollectorViewModel<T>` → Compose screens. The view models belong to the activity, so the dashboard and the detail screens show the same snapshot.

For AI agents: collectors → `ReportExporter` → preview → file saved by the user → MCP server → agent.

## Decisions

**Every value is a `Reading`.** It is either `Available(value)` or `Unavailable(reason, detail)`. Placeholders such as `Build.UNKNOWN` become `NOT_REPORTED`, and exceptions become `RESTRICTED` or `ERROR`. Values are read independently, so one failing API does not hide the others.

**Collectors are tested without a device.** `DevicePlatform` isolates the static `Build` fields behind an interface. The other collectors run against Robolectric's simulated framework.

**A partial inventory is refused.** Without `QUERY_ALL_PACKAGES`, Android silently hides apps. The apps collector then reports itself as restricted instead of returning an incomplete list.

**Sensitive means what the device says.** A permission is sensitive when the running system classifies it as dangerous, so GrapheneOS-specific permissions follow its own classification.

**Shizuku is optional and narrow.** `DiagnosticsService` runs in a separate process with the identity of Shizuku, normally ADB. Its interface has two fixed, read-only operations and never accepts a command. The process starts for one read and is stopped right after. Authorization is checked before every read.

**Data of other users is dropped at the source.** ADB sees every Android user on the device. The privileged process keeps only system components and apps of the user who runs DroidPilot, so the rest never reaches the app.

**The app is checked on hosted emulators.** `scripts/emulator_check.py` drives the real app and the official Shizuku release on Android 16 and 17, on every pull request. It covers Shizuku missing, stopped, unauthorized, active, and stopped while in use. It also exports a report through the system file picker, which the MCP server then reads.

**The bridge to AI agents is a file.** The user selects, previews and saves a report, then copies it to the computer where the MCP server runs. The app needs no `INTERNET` permission, no open port and no pairing, and nothing leaves the phone without a visible action. The cost is that the data is a snapshot. A live connection would need an authenticated bridge and a documented change to the guarantee of no internet access.

**The report format is versioned and tested on both sides.** `tests/fixtures` holds one report. The Android tests must produce it and the MCP server tests must read it. Fields are listed explicitly, so a new collector field is not shared until someone adds it. The server rejects a report that does not match the format. `formatVersion` changes with any incompatible change; a new section is optional for the server, so older reports stay readable.

**The MCP server is local and read-only.** It uses the official TypeScript SDK over stdio. Its path comes from the command line, so an agent cannot make it open another file. When a tool takes a report name, it must be one of the reports in that directory.

**AI diagnostics live in the MCP server, not in the app.** Any MCP client can use them with the model of its choice, including a local one, so DroidPilot depends on no AI provider and holds no API key. An assistant inside the app would need the `INTERNET` permission, or a model running on the phone.

**An agent cannot invent a source.** `create_diagnostic_report` takes the path of each value, not the value. The server reads the value from the report, and rejects a path that is missing or unknown. It cannot check that the agent interprets the value correctly, which is why both appear side by side.

**The security audit uses fixed rules.** It gives the same result whatever the model, and lists what it did not check. It never labels an app as malicious.

**The history is the directory of reports.** The user decides which reports to keep, and the server stores nothing. `compare_reports` never treats an unknown value as a change, and separates measurements that always vary, such as the battery level, from changes of the device. A report does not name the Android user, so a different installation date of DroidPilot triggers a warning that the reports may come from different profiles.

**Anomalies come from published rules, not from a learned baseline.** A few reports are not enough to know what is usual for a device. Every rule shows its value and its limit, and a rule without enough data is listed as not checked. Memory in use is left out, because Android fills it on purpose.

**No dependency injection framework.** `DroidPilotApplication` creates the collectors.

**GrapheneOS is not detected.** The build number is shown as reported. Guessing the operating system from build strings would be unreliable; hardware attestation is a candidate for the Security Auditor.
