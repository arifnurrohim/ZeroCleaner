# Zero Cleaner

A free and open source Android cache cleaner powered by Shizuku / Porter shell access. No ads, no trackers, no limits, and no Accessibility service required.

Package: `app.arifnurrohim.cleaner`

## Features

- Cache analysis from actual app cache directories (`cache`, `code_cache`, and external cache) with a `dumpsys diskstats` fallback
- Multi-select cleaning with confirmation
- Whitelist protection and one-tap star toggles
- Cleaning history with per-app details
- Auto mode, Turbo mode (enabled by default), and ignore-tiny-cache options
- Automatic cache check on launch and when opening the Apps tab (enabled by default)
- Three theme colors: Lavender, Teal, Pink
- Home dashboard with storage gauge, Total/Used/Cache stats, and cache chart
- Signed release builds without ads or paid limitations

## Requirements

- Android 8.0+ (API 26)
- [Shizuku](https://shizuku.rikka.app/) or a Shizuku-compatible provider such as Porter running and authorized

## Building

The build uses a self-contained shell script rather than Gradle.

Prerequisites:

- JDK 17 or newer
- Android SDK with a platform under `platforms/` (`android-37`, `android-36`, or `android-35`) and matching build-tools
- `bash`

```bash
bash tools/build.sh
```

The APK is written to `build/ZeroCleaner-<version>.apk`.

The script loads signing variables from `env_ZeroCleaner` when present:

```bash
KEY_ALIAS=ZeroCleaner
KEYSTORE=release.keystore
STORE_PASS=your-store-password
KEY_PASS=your-key-password
```

`env_ZeroCleaner` and `release.keystore` are local-only and excluded from version control. Without them, the script signs with a generated debug key.

## Project layout

- `app/src/main/java/app/arifnurrohim/cleaner/` - activities, adapters, storage helpers, and Shizuku integration
- `app/src/main/res/` - layouts, drawables, colors, styles, strings
- `app/src/main/AndroidManifest.xml` - package, provider, and activities
- `libs/` - Shizuku API and provider jars
- `tools/build.sh` - resource compilation, Java compilation, dexing, alignment, and signing
- `version.properties` - version name/code

## Third-party components

- [Shizuku](https://github.com/RikkaApps/Shizuku-API) API libraries (Apache License 2.0), included under `libs/`

## License

GNU General Public License v3.0. See [LICENSE](LICENSE).

Source: https://github.com/arifnurrohim/ZeroCleaner
