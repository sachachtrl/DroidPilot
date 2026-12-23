# DroidPilot

Open-source Android diagnostics, designed to give AI agents structured, read-only access to real device information. It works without Google Play Services, root or an account, with particular attention to GrapheneOS.

> **Status: early alpha.** The app inspects the device, its apps, battery and network. There is no AI agent or MCP server yet; see the [roadmap](docs/roadmap.md).

## What works

- Device identity, Android version, security patch, build and kernel
- Processor, storage and memory
- Installed apps, with requested and granted permissions
- Battery level, health, temperature and charge cycles
- Active network, addresses and DNS configuration
- Optional extended access through [Shizuku](https://shizuku.rikka.app/): battery consumption per app and recent crashes
- An explicit reason whenever Android does not provide a value

The app has no internet access. It uses two install-time Android permissions, and Shizuku only if you allow it, as explained in [Permissions and data collected](docs/permissions.md). Everything it reads stays in memory on the device.

## Build

You need JDK 17 or later and the Android SDK (platform 37.2, build-tools 36.0.0). Set `ANDROID_HOME`, or `sdk.dir` in `android/local.properties`.

```sh
cd android
./gradlew assembleDebug                              # app/build/outputs/apk/debug/app-debug.apk
./gradlew :core:test testDebugUnitTest lintDebug     # tests and lint
```

Requires Android 12 (API 31) or later to run.

## Documentation

- [Architecture](docs/architecture.md)
- [Permissions and data collected](docs/permissions.md)
- [Roadmap](docs/roadmap.md)
- [Changelog](CHANGELOG.md)

## License

[GPL-3.0](LICENSE)
