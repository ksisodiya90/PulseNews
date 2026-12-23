# PulseNews

A modern, Google-standard Android RSS news reader built with **Kotlin**, **Jetpack Compose**, and **Material 3 Expressive**.

## Highlights

- **Material 3 Expressive Design (`material3:1.5.0-alpha18`)**
  - `MaterialExpressiveTheme` + `MotionScheme.expressive()` spring motion physics
  - Android 12+ Material You dynamic color with a curated editorial light/dark fallback palette
  - `LargeFlexibleTopAppBar`, `MediumFlexibleTopAppBar`, `PullToRefreshDefaults.LoadingIndicator`, `ContainedLoadingIndicator`, `LinearWavyProgressIndicator`, shape-morphing `TonalToggleButton`s, `FloatingActionButtonMenu`, and `MaterialShapes` avatars
- **Today Feed, Bookmarks & Distraction-Free Reader**
  - Featured hero story card, scannable editorial cards, pull-to-refresh, inline headline search, All/Unread filters, topic chips, and persistent offline bookmarks
  - Clean in-app reader with font-size slider, Sans/Serif toggle, share sheet, and Chrome Custom Tabs launch
- **RSS Sources & Feed Health Center**
  - View all subscribed RSS sources with live **Health Diagnostics** (`Healthy`, `Slow / Empty`, `Error`), HTTP status code, latency (`ms`), item counts, and error details
  - Run single-feed checks or concurrent **Check All** scans with real-time wavy progress
  - Delete sources cleanly (cascade-removing cached articles)
  - Add new sources via **Search & Discover** (curated directory + live Feedly online search + website domain auto-discovery) or **Custom RSS Link** with live validation & headline preview

## Download APK

Download the signed installable APK (`PulseNews-v1.0.0.apk`, Android 8.0+ / API 26–36) from the [Releases](https://github.com/ksisodiya90/PulseNews/releases) page.

## Build From Source

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```
