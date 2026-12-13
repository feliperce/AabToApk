![Kotlin Badge](https://img.shields.io/badge/kotlin-v2.5.0-%237F52FF?logo=kotlin)
![Compose Badge](https://img.shields.io/badge/compose_multiplatform-v1.13.0-%234285F4?logo=jetpackcompose)
![Platform Windows Badge](https://img.shields.io/badge/platform-windows-%230078D4?logo=windows)
![Platform Linux Badge](https://img.shields.io/badge/platform-Linux-%23FCC624?logo=linux)
![Platform MacOS Badge](https://img.shields.io/badge/platform-macOS-%23000000?logo=macos)
![Android Badge](https://img.shields.io/badge/platform-Android-%2334A853?logo=android)
![WebAssembly](https://img.shields.io/badge/platform-WebAssembly-%23654FF0?logo=webassembly)

# AabToApk - Extract .apk from .aab

AabToApk is a cross-platform tool that allows developers to extract and sign APK files from Android App Bundles (AAB) completely locally. Built with Kotlin Multiplatform and Compose Multiplatform, it runs 100% offline across Desktop, Android, and Web without any backend server.

## Screenshots

| Desktop | Web | Android |
| :---: | :---: | :---: |
| <a href="docs/screenshots/desktop.png"><img src="docs/screenshots/desktop.png" alt="AabToApk Desktop" height="240" /></a> | <a href="docs/screenshots/web.png"><img src="docs/screenshots/web.png" alt="AabToApk Web" height="240" /></a> | <a href="docs/screenshots/android.png"><img src="docs/screenshots/android.png" alt="AabToApk Android" height="240" /></a> |

<sub>Click any screenshot to view it in full size.</sub>

## Features

- Extract **Universal APK** across Desktop, Android, and Web, plus **APKS** on Desktop
- 100% local processing — no backend server required, files never leave your device
- Built-in debug signing or custom JKS / PKCS#12 keystores (`.keystore`, `.jks`, `.p12`, `.pfx`)
- 16 KB page-size alignment for uncompressed native libraries (`.so`), compatible with Android 15+
- Zero-config Desktop setup with bundled `aapt2` and optional SDK/ADB settings
- Material 3 Expressive interface with extraction history and saved keystore profiles

## Platforms & Format Support

| Platform | Output Formats | Dynamic Feature Modules | Notes |
| --- | --- | --- | --- |
| **Desktop** (Windows, macOS, Linux) | Universal APK, APKS | Supported (via `bundletool` + bundled `aapt2`) | Optional ADB device install; falls back to local Universal APK extraction if `aapt2` is unavailable |
| **Android** | Universal APK | Not supported (base module only) | Extracts and signs offline on device and launches the system installer |
| **Web** (WebAssembly) | Universal APK | Not supported (base module only) | Runs in a dedicated Web Worker with no file size limit |

### Desktop (Windows, macOS, Linux)
- Native application with drag-and-drop extraction, ADB device selector, and direct installation
- Bundles `aapt2` out of the box (Linux x86_64, macOS universal, Windows x86_64) and defaults output to `~/Downloads/AabToApk`
- All Settings fields (`aapt2`, `adb`, output folder) are optional
- Available as native installers (MSI, DMG, DEB)

### Android
- Fully offline mobile application with no internet or broad storage permissions required
- Reads `.aab` and keystore files via Storage Access Framework (SAF), signs locally with APK Signature Scheme v2, and opens Android's package installer

### Web
- Runs entirely in the browser on a dedicated background Web Worker
- Files never leave the user's device, with no upload or file size limit

## Development

### Prerequisites
- JDK 21
- Android SDK (only required for building `:androidApp` or optional `adb` device installation on Desktop)

### Project Structure
- **androidApp**: Android application entry point
- **composeApp**: Shared application UI and logic for Android and Desktop
- **webApp**: WebAssembly browser application module
- **localExtractor**: Pure-Kotlin AAB-to-APK converter, binary XML/ARSC encoder, 16 KB zip aligner, keystore reader (JKS + PKCS#12), and APK Signature Scheme v2 signer used by Android, Web, and Desktop fallback
- **extractor**: Desktop `bundletool` and `adb` wrapper
- **sharedui**: Shared UI components and Material 3 Expressive theme

### Building and Running

#### Desktop Application
```bash
./gradlew :composeApp:run
```

Package native installer for the current OS:
```bash
./gradlew :composeApp:packageDistributionForCurrentOS
```

#### Android Application
```bash
./gradlew :androidApp:installDebug
```

#### Web Application
```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```

#### Running Tests
```bash
./gradlew :localExtractor:jvmTest :composeApp:desktopTest
```

## Architecture
- Multi-module Kotlin Multiplatform architecture
- MVI (Model-View-Intent) pattern for UI state management
- Dependency injection with Koin
- Local persistence with Room and DataStore

## License
This project is licensed under the MIT License - see the LICENSE file for details.
