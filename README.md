# DroidPilot

Open-source Android diagnostics, designed to give AI agents structured, read-only access to real device information. It works without Google Play Services, root or an account, with particular attention to GrapheneOS.

> **Status: early alpha.** Only the Device Inspector exists today. There is no AI agent, MCP server or Shizuku integration yet; see the [roadmap](docs/roadmap.md).

## What works

- Device identity, Android version, security patch, build and kernel
- Processor, storage and memory
- An explicit reason whenever Android does not provide a value

The app requests no Android permission, not even network access. Everything it reads stays in memory on the device.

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
