# BackDesk

[![CI](https://github.com/HK560/BackDesk/actions/workflows/ci.yml/badge.svg)](https://github.com/HK560/BackDesk/actions/workflows/ci.yml)

A spatial planar app launcher and package management utility built for **PICO OS 6** using the **PICO Spatial SDK**.

## Features

- **App Library & Filtering**: Browse User Apps, System Apps, Pinned Apps, Recent Launches, and Hidden Apps (accessible via a five-tap title gesture), plus an Advanced **All Packages** view for non-launcher and no-UI packages.
- **Search, Sort & Layouts**: Real-time search by app name or package ID, Grid and List views, sorting (Name, Recently Used, Install Date), and package-type filtering.
- **Custom Categories**: Create, rename, and delete custom categories, and assign apps to multiple categories.
- **App Customization**: Override display names and customize app icons using local images or built-in preset icons.
- **Package Components Inspector**: Inspect declared `Activities` and `Services` for any installed package, launch exported/VR entries directly, start services, or set a custom default launch entry.
- **Appearance & Localization**: Supports Auto/Light/Dark themes and System/English/Simplified Chinese (`en` / `zh`) languages.

## Project Structure

- **Application ID**: `com.elbadaernu.vr.backdesk`
- **`:app`**: SpatialUI presentation layer, `WindowContainer` configuration (`BackDeskMainWindow`), ViewModel, and Android platform bridges.
- **`:core-launcher`**: Pure launcher domain models, package catalog scanning, launch/service controller, customization JSON persistence, icon loader/store, and query engine.

## Requirements

- **JDK**: 11 or newer
- **Android SDK**: Compile / Target SDK 35 (`minSdk` 35 for `:app`, 29 for `:core-launcher`)
- **Build Toolchain**: Android Gradle Plugin `8.11.0`, Kotlin `2.0.0`, PICO Spatial SDK BOM `6.3.4`
- **Maven Repositories**: Google, Maven Central, and Volcengine Maven (`https://artifact.bytedance.com/repository/Volcengine/`, preconfigured in `settings.gradle.kts`)

## Build & Test

Run unit tests across all modules:

```bash
./gradlew test
```

Build the debug APK (includes `arm64-v8a` and `x86_64` ABIs for real devices and PICO emulator):

```bash
./gradlew :app:assembleDebug
```

Build the release APK (`arm64-v8a`):

```bash
./gradlew :app:assembleRelease
```

On Windows PowerShell, use `.\gradlew.bat` in place of `./gradlew`.

## Documents

- [App Freeze (Shizuku) Feasibility Record](docs/app-freeze-shizuku-poc.md): emulator verification results, PICO platform limits, and production design draft.
- [App Freeze Real-device Debug Checklist](tasks/freeze-real-device-checklist.md): step-by-step checks for PICO Space Pro when hardware is available.

## CI / CD

- **Continuous Integration ([`.github/workflows/ci.yml`](.github/workflows/ci.yml))**: Runs on every push/PR to `main` and manual dispatch. Executes unit tests (`./gradlew test`), builds both Debug and Release APKs, and uploads test reports and the Debug APK as workflow artifacts.
- **Release Pipeline ([`.github/workflows/release.yml`](.github/workflows/release.yml))**: Triggered by pushing a `v*` tag (e.g. `v1.0.0`) or via `workflow_dispatch`. Builds APKs, generates `SHA256SUMS.txt`, and publishes a GitHub Release.
  - **Optional Release Signing**: Configure repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` to sign the Release APK; when omitted, an unsigned Release APK is published alongside the Debug APK.

## License

This project is licensed under the [MIT License](LICENSE).
