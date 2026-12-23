# Changelog

Versions follow [Semantic Versioning](https://semver.org/).

## 1.0.0-rc.1 - 2026-12-23

### Changed

- **Uninstall the 0.x alphas first.** Releases are now signed with a dedicated key instead of a test key, so Android refuses to install over them. Nothing is lost: DroidPilot keeps no data.
- The APK is optimized and no longer debuggable. Class names stay readable.
- The emulator checks run on the optimized APK.

### Added

- MCP server: `list_reports` and `compare_reports` show what changed between two exports, and a prompt to review it.
- MCP server: `detect_anomalies` applies published rules to the newest report, and checks storage and battery capacity trends when there are enough reports.

### Verified

- 0.5.0-alpha.1 on a physical GrapheneOS device running Android 17: export with security settings, audit and diagnostic report.

## 0.5.0-alpha.1 - 2026-12-23

### Added

- Security: screen lock, storage encryption, developer options and USB debugging, in the app and in reports. No new permission.
- MCP server: `get_security_status`, `run_security_audit`, and `create_diagnostic_report`, which rejects sources that are not in the report.
- MCP server: prompts to investigate a problem, review security and review the battery.

### Known limitations

- The audit applies fixed rules to a snapshot. It cannot confirm a vulnerability or detect malware.
- Android 17 hides developer options and USB debugging from apps. DroidPilot reports them as restricted instead of off, and the audit lists them as not checked.
- The new security readings have not been tested on a physical device or on GrapheneOS.

### Verified

- 0.4.0-alpha.1 on a physical GrapheneOS device running Android 17: a report exported by the app is read by the MCP server.

## 0.4.0-alpha.1 - 2026-12-23

### Added

- Reports for AI agents: choose the content, preview the exact file, then save it. No new permission and still no internet access. IP addresses, DNS servers and extended access data are left out by default.
- MCP server that lets AI agents read these reports on a computer, with eight read-only tools.

### Known limitations

- A report is a snapshot. Export a new one to update the data.
- Export has not been tested on a physical device or on GrapheneOS.

### Verified

- 0.3.0-alpha.1 on a physical GrapheneOS device running Android 17: it starts, and the extended access screen reports that Shizuku is missing.

## 0.3.0-alpha.1 - 2026-12-23

### Added

- Optional extended access through Shizuku: battery consumption per app and recent crashes. Both are fixed, read-only operations that ignore other user profiles.
- Automated build, tests and lint on GitHub for every push and pull request, and checks of the running app on Android 16 and 17 emulators for every pull request.

### Changed

- Local builds are limited to use less memory.

### Fixed

- The About screen and the documentation now mention the Sensors permission that GrapheneOS can grant by default.

### Known limitations

- Extended access has not been tested on a physical device or on GrapheneOS.
- On Android 17, Shizuku 13.6.0 does not detect apps that were already open. Close DroidPilot completely and reopen it.

### Verified

- 0.2.0-alpha.1 on a physical GrapheneOS device running Android 17: dashboard, battery, network and app inventory.

## 0.2.0-alpha.1 - 2026-12-23

### Added

- Apps: searchable inventory with versions, installer, and requested and granted permissions. Can be sorted by sensitive access.
- Battery: charge, measurements, health and charge cycles.
- Network: active connection, addresses, DNS and private DNS.
- Dashboard summary of every section.

### Changed

- Two Android permissions are now requested: `ACCESS_NETWORK_STATE` and `QUERY_ALL_PACKAGES`. There is still no internet access.
- Values stand out better from their labels.
- About is now reached from the dashboard.

### Known limitations

- The new sections have been tested against a simulated Android framework, not yet on a physical device.
- Battery consumption per app is reserved by Android for system apps.
- DNS resolution and connectivity tests are not included, because they need internet access.

### Verified

- 0.1.0-alpha.1 was validated on a physical GrapheneOS device running Android 17: every Device Inspector value was available.

## 0.1.0-alpha.1 - 2026-12-23

### Added

- Device Inspector: identity, system, processor, storage and memory.
- Dashboard, Device and About sections, in English and French, with light and dark themes.
- Explicit reasons for information that is unavailable.

### Known limitations

- Tested against a simulated Android framework (API 31 and 36), not yet on a physical device or GrapheneOS.
