# DroidPilot

Open-source Android diagnostics, designed to give AI agents structured, read-only access to real device information. It works without Google Play Services, root or an account, with particular attention to GrapheneOS.

> **Status: release candidate for 1.0.** The app inspects the device, its apps, battery, network and security settings, and exports reports that AI agents can read through an MCP server. See the [roadmap](docs/roadmap.md) for what is missing.

## What works

- Device identity, Android version, security patch, build and kernel
- Processor, storage and memory
- Installed apps, with requested and granted permissions
- Battery level, health, temperature and charge cycles
- Active network, addresses and DNS configuration
- Security settings: screen lock, encryption, developer options and USB debugging
- Optional extended access through [Shizuku](https://shizuku.rikka.app/): battery consumption per app and recent crashes
- Reports for AI agents: you choose the content, preview it and save a file, which the [MCP server](mcp-server/README.md) reads on your computer
- Guided investigations and a security audit in any MCP client, with diagnostic reports whose sources are checked
- An explicit reason whenever Android does not provide a value

The app has no internet access. It uses two install-time Android permissions, and Shizuku only if you allow it, as explained in [Permissions and data collected](docs/permissions.md). Everything it reads stays in memory on the device unless you save a report.

## Build

You need JDK 17 or later and the Android SDK (platform 37.2, build-tools 36.0.0). Set `ANDROID_HOME`, or `sdk.dir` in `android/local.properties`.

```sh
cd android
./gradlew assembleDebug                              # app/build/outputs/apk/debug/app-debug.apk
./gradlew :core:test testDebugUnitTest lintDebug     # tests and lint
./gradlew assembleRelease                            # optimized and unsigned, see docs/releasing.md
```

Requires Android 12 (API 31) or later to run.

## Documentation

- [MCP server](mcp-server/README.md)
- [Architecture](docs/architecture.md)
- [Permissions and data collected](docs/permissions.md)
- [Releases and signing key](docs/releasing.md)
- [Roadmap](docs/roadmap.md)
- [Changelog](CHANGELOG.md)

## License

[GPL-3.0](LICENSE)
