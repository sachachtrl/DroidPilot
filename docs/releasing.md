# Releases

## Check an APK

Releases from 1.0.0-rc.1 are signed with the DroidPilot key. SHA-256 of its certificate:

```
414419212e8cd0ed3509eade08b9afade11b6e084198bc77118f0d4bcdc34ae7
```

`apksigner verify --print-certs droidpilot.apk` must show the same value. Android then refuses any update signed with another key.

The 0.x alphas were signed with a test key. Uninstall them before installing a later version. DroidPilot keeps no data, so nothing is lost, and saved reports stay where you saved them.

## Make a release

1. Update `versionCode` and `versionName` in `android/app/build.gradle.kts`, the version of `mcp-server`, and `CHANGELOG.md`.
2. Open a pull request. The emulator workflow builds the optimized APK, and checks it on Android 16 and 17.
3. Download the `apk` artifact of that workflow, and sign it:

   ```sh
   scripts/sign_release.sh app-release-unsigned.apk droidpilot-<version>.apk
   ```

4. Merge, tag `v<version>`, and attach the APK to the GitHub release with its SHA-256.

The key never goes into the repository or GitHub Actions. CI signs its copy with a throwaway key, only to install it on the emulator.
