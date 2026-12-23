# Changelog

Versions follow [Semantic Versioning](https://semver.org/).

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
