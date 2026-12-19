# CompactKeys

A lightweight, offline, zero-permission Android soft keyboard (`com.compactkeys.ime`) featuring narrow rounded keycaps, dedicated diacritic keys (such as `ä`, `ö`, `ü`, `ñ`, `å`), classic light/dark grey themes, and 12 built-in language layouts.

CompactKeys is designed for Android users who prefer the compact key proportions, wider horizontal key spacing, and dedicated top-level umlaut/diacritic layout commonly found on Apple's iOS keyboard, implemented from scratch using native Android Canvas rendering.

## Screenshots

| Deutsch (QWERTZ) · Dark Grey | Deutsch (QWERTZ) · Light Grey |
| :---: | :---: |
| ![Deutsch Dark Grey](screenshots/keyboard_de_dark.png) | ![Deutsch Light Grey](screenshots/keyboard_de_light.png) |

| English (US) · Dark Grey | Deutsch (QWERTZ) · OLED Black |
| :---: | :---: |
| ![English US Dark Grey](screenshots/keyboard_en_dark.png) | ![Deutsch OLED Black](screenshots/keyboard_de_oled.png) |

| `123` Numbers & Symbols | Emoji Panel |
| :---: | :---: |
| ![Numbers and Symbols](screenshots/keyboard_symbols_dark.png) | ![Emoji Panel](screenshots/keyboard_emoji_dark.png) |

<details>
<summary>Full-screen Settings &amp; Multi-Language Picker preview</summary>
<br>
<p align="center">
  <img src="screenshots/de_dark.png" alt="CompactKeys Settings and German QWERTZ" width="320">
  <img src="screenshots/de_light.png" alt="CompactKeys Settings and Light Grey Theme" width="320">
</p>
</details>

## Features

- **12 Built-In Language Layouts**
  - **Deutsch (`de_DE`)** — 11-key QWERTZ with dedicated `ü`, `ö`, `ä` keys (instead of hiding them behind long-press)
  - **English US (`en_US`) & English UK (`en_GB`)** — 10-key top row + centered 9-key middle row (`$` / `£`)
  - **Français (`fr_FR`)** — AZERTY
  - **Español (`es_ES`)** — QWERTY with dedicated `ñ`
  - **Italiano (`it_IT`)**, **Nederlands (`nl_NL`)**, **Português (`pt_PT`)**, **Polski (`pl_PL`)**
  - **Türkçe (`tr_TR`)** — Dedicated `ğ`, `ü`, `ş`, `ı`, `ö`, `ç`
  - **Svenska (`sv_SE`)** — Dedicated `å`, `ä`, `ö`
  - **Русский (`ru_RU`)** — 11-key ЙЦУКЕН
- **Instant Language Switching** — Tap **🌐** to cycle through enabled languages (long-press **🌐** for the Android keyboard switcher).
- **Classic Grey & OLED Themes** — Defaults to **Auto Grey** (dark grey `#1C1C1E` / `#47474A` / `#2E2E30` in dark mode; light grey `#D1D4D9` / `#FFFFFF` / `#ADB3BE` in light mode), plus manual **Dark Grey**, **Light Grey**, and **OLED Black** modes.
- **Ergonomic Typing UX**
  - Narrow visual keycaps (`4.6 dp` default gap, `43 dp` height) with expanded invisible hitboxes so rapid typing stays accurate
  - Multi-touch key rollover, floating key press preview popup, slide-to-select long-press accents (`s → ß`, `" → „ “ ” « »`, etc.)
  - Spacebar cursor trackpad (hold & slide left/right on Space)
  - Repeating backspace with word-delete acceleration, double-space period (`. `), Shift & double-tap Caps Lock, auto-capitalization
  - Built-in categorized emoji picker and lightweight offline word suggestions
  - In-app **Settings** with a live test input box and sliders for key height, horizontal gap, row gap, and bottom chin height
- **Privacy-First** — Zero Android permissions, no network access, no telemetry, no third-party libraries.

## Building & Installing

Requires **JDK 17+** and the **Android SDK** (`platforms;android-35` + `build-tools;35.0.0`, or newer). No Gradle download is required.

```powershell
# Build a signed APK at .\build\CompactKeys.apk
powershell -ExecutionPolicy Bypass -File .\build.ps1

# Build, install, enable, and activate on a connected Android device via ADB
powershell -ExecutionPolicy Bypass -File .\build.ps1 -Install
```

## Project Structure

- `AndroidManifest.xml` — IME service & settings activity manifest
- `res/xml/method.xml` — Registered Android IME subtypes for all 12 languages
- `src/com/compactkeys/ime/LanguageLayout.java` — Language layout definition
- `src/com/compactkeys/ime/Layouts.java` — All 12 layouts, symbol layers, and accent maps
- `src/com/compactkeys/ime/CompactKeyboardView.java` — Custom Canvas renderer, hit-testing, popups, and trackpad
- `src/com/compactkeys/ime/CompactImeService.java` — Android `InputMethodService`
- `src/com/compactkeys/ime/EmojiPanelView.java` — Categorized emoji picker
- `src/com/compactkeys/ime/WordPredictor.java` — Lightweight offline suggestion engine
- `src/com/compactkeys/ime/Prefs.java` — Preferences storage
- `src/com/compactkeys/ime/SettingsActivity.java` — In-app settings UI & live test box
- `build.ps1` — Direct `aapt2` / `javac` / `d8` / `zipalign` / `apksigner` build script

## Trademark & Affiliation Disclaimer

CompactKeys is an independent open-source project and is **not affiliated with, endorsed by, sponsored by, or connected to Apple Inc.** in any way. All source code, vector glyphs, and assets in this repository are original implementations. Any mention of Apple or iOS in this README is used strictly for descriptive comparison (nominative fair use). Apple and iOS are registered trademarks of Apple Inc., and all other trademarks are the property of their respective owners.

## License

Licensed under the [MIT License](LICENSE).
