![Kotlin Badge](https://img.shields.io/badge/kotlin-v2.5.0-%237F52FF?logo=kotlin)
![Compose Badge](https://img.shields.io/badge/compose_multiplatform-v1.13.0-%234285F4?logo=jetpackcompose)
![Platform Windows Badge](https://img.shields.io/badge/platform-windows-%230078D4?logo=windows)
![Platform Linux Badge](https://img.shields.io/badge/platform-Linux-%23FCC624?logo=linux)
![Platform MacOS Badge](https://img.shields.io/badge/platform-macOS-%23000000?logo=macos)
![Android Badge](https://img.shields.io/badge/platform-Android-%2334A853?logo=android)
![WebAssembly](https://img.shields.io/badge/platform-WebAssembly-23000000?logo=webassembly&color=%23654FF0)

# AabToApk - Extract .apk from .aab

AabToApk is a cross-platform tool that allows developers to extract and sign APK files from Android App Bundles (AAB) completely locally. Built with Kotlin Multiplatform, it runs 100% offline across Desktop, Android, and Web without any backend server.

<p align="center">
  <img src="https://github.com/user-attachments/assets/25b4e1a1-daeb-42f8-8f4d-8f8fec949845" width=50% height=50%>
</p>

## Features

- Extract Universal APK (and APKS on Desktop) from AAB bundles
- 100% local processing across Windows, macOS, Linux, Android, and Web — no backend server required
- Built-in debug signing or custom JKS / PKCS#12 keystores (`.keystore`, `.jks`, `.p12`, `.pfx`)
- Material 3 Expressive interface
- Extraction history and saved keystore profiles

## Platforms

### Desktop (Windows, macOS, Linux)
- Native application with local extraction and ADB installation
- Available as native installers (MSI, DMG, DEB)

### Android
- Fully offline mobile application
- Extracts and signs Universal APKs directly on device and launches the system installer

### Web
- Runs entirely in the browser on a dedicated background worker
- Files never leave the user's device, with no file size limit

## Development

### Prerequisites
- JDK 21
- Android SDK (for Android builds and Desktop tools)

### Project Structure
- **androidApp**: Android application entry point
- **composeApp**: Shared application UI and logic for Android and Desktop
- **webApp**: Web application module
- **localExtractor**: Pure-Kotlin AAB-to-APK converter, binary XML/ARSC encoder, keystore reader (JKS + PKCS#12), and APK Signature Scheme v2 signer used by Android and Web
- **extractor**: Desktop bundletool and ADB wrapper
- **sharedui**: Shared UI components and Material 3 theme

### Building and Running

#### Desktop Application
```bash
./gradlew :composeApp:run
```

#### Android Application
```bash
./gradlew :androidApp:installDebug
```

#### Web Application
```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```

## Architecture
- Multi-module Kotlin Multiplatform architecture
- MVI (Model-View-Intent) pattern for UI state management
- Dependency injection with Koin
- Local persistence with Room and DataStore

## License
This project is licensed under the MIT License - see the LICENSE file for details.
