<div align="center">

<a href="https://play.google.com/store/apps/details?id=com.annonymous.gambartulis">
  <img src="docs/assets/banner.svg" alt="IFLab GPS Camera — Ad-Free Native Android Field Camera" width="100%" />
</a>

<br /><br />

<a href="https://play.google.com/store/apps/details?id=com.annonymous.gambartulis">
  <img src="docs/assets/google-play-badge.svg" alt="Get it on Google Play" height="56" />
</a>

<br /><br />

![Version](https://img.shields.io/badge/Version-2.0.0-FBBF24?style=flat-square&labelColor=17191E)
![Platform](https://img.shields.io/badge/Android-7.0%2B_(API_24)-4ADE80?style=flat-square&labelColor=17191E)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-8CA6FF?style=flat-square&labelColor=17191E)
![CameraX](https://img.shields.io/badge/Camera-CameraX_4%3A3-F4F5F7?style=flat-square&labelColor=17191E)
![Ad-Free](https://img.shields.io/badge/Ads-100%25_Ad--Free-4ADE80?style=flat-square&labelColor=17191E)

<br />

[Download on Google Play](https://play.google.com/store/apps/details?id=com.annonymous.gambartulis) &nbsp;·&nbsp; [App Promo](#app-promo) &nbsp;·&nbsp; [Features](#features) &nbsp;·&nbsp; [Tech Stack](#tech-stack--architecture) &nbsp;·&nbsp; [Build Locally](#building-locally)

</div>

---

## Why IFLab GPS Camera?

Most GPS camera apps on the Play Store interrupt field documentation with full-screen ads, bloated overlays, and slow shutter pipelines. **IFLab GPS Camera** is a fast, distraction-free, **100% ad-free** native Android camera utility built with **Kotlin, Jetpack Compose, and CameraX** for **Informatics Lab (IFLab)**—designed around a unified neutral-dark Material 3 interface where the viewfinder and GPS telemetry lead.

---

## App Promo

<div align="center">

<a href="docs/assets/promo-16x9.mp4">
  <img src="docs/assets/promo-preview.webp" alt="IFLab GPS Camera — Official App Promo Motion Graphic" width="100%" />
</a>

<br />

<sub>Click the preview to watch the <a href="docs/assets/promo-16x9.mp4">full 1080p 60fps MP4 promo with sound</a>.</sub>

</div>

---

## Features

| Area | Capabilities |
| :--- | :--- |
| **Orientation-Aware GPS Watermark** | Tracks physical device orientation (`portrait`, `landscape-left`, `landscape-right`, `upside-down`) with hysteresis filtering so the GPS stamp always sits cleanly at the physical bottom of both the live 3:4 viewfinder and upright saved photos. |
| **Live Satellite Map Thumbnail** | Embeds a MapTiler `satellite-v2` tile (zoom 17) with a pin at your exact fractional coordinates, reverse-geocoded street/city address, coordinates, and timestamp—cached in memory for instant shutter response. |
| **Precision Viewfinder Controls** | Tap-to-focus animated reticle, pinch-to-zoom + dynamic quick zoom presets (`0.5×`/`0.6×`, `1×`, `2×`), optional 3×3 rule-of-thirds composition grid, flash toggle, rear/front switch, horizontal mirror toggle, and cancelable timer (`Off / 3s / 5s / 10s`). |
| **Live GPS & EXIF Diagnostics** | Tap the live **GPS Locked** instrument pill to inspect coordinates, accuracy, altitude, and full address, copy coordinates, or force a fresh fix. Every photo embeds standard GPS & DateTime EXIF tags. |
| **Zoomable Preview & Photo Details** | Full-screen swipeable preview with pinch-to-zoom and double-tap zoom, plus a clean tabular **Photo Details** sheet showing resolution, file size, GPS coordinates, altitude, **Copy Coords**, and **Open in Maps**. |
| **Date-Grouped Multi-Select Gallery** | Saves full-resolution JPEGs to `Pictures/IFLab GPS Camera` (`HH_mm_ss_dd_MM_yyyy.jpg`) with a date-grouped 3-column album grid supporting long-press multi-select batch **Share** and **Delete**. |
| **Streamlined Settings & Logo Picker** | Native Material 3 edge-to-edge settings with `24-Hour` / `AM/PM` time format and an interactive **3:4 mini-viewfinder Logo Position picker** (`Top-Left`, `Top-Right`, `Bottom-Left`, `Bottom-Right`) that mirrors your live grid preference. |

---

## Tech Stack & Architecture

<details>
<summary><strong>Expand technical stack &amp; project modules</strong></summary>

<br />

| Layer | Technology |
| :--- | :--- |
| **UI & Theme** | Jetpack Compose · Material Design 3 (unified neutral-dark camera utility palette, edge-to-edge) |
| **Camera Pipeline** | AndroidX CameraX (`PreviewView`, `ImageCapture`, `FocusMeteringAction`, `ZoomState`) |
| **Watermark & EXIF** | Native Android `Canvas` compositing at full 4:3 capture resolution · `AndroidX ExifInterface` |
| **Location & Maps** | Google Play Services `FusedLocationProviderClient` · Android `Geocoder` · MapTiler `satellite-v2` tiles |
| **Media & Persistence** | `MediaStore` (`Pictures/IFLab GPS Camera`) · Coil Compose · Jetpack DataStore Preferences |
| **Sensors** | `OrientationEventListener` with hysteresis filtering (`DeviceOrientationObserver`) |

```text
app/src/main/java/com/annonymous/gambartulis/
├── MainActivity.kt                  # Edge-to-edge host, permissions, share & Maps intents
├── camera/
│   ├── CameraController.kt          # CameraX binding, tap-to-focus, zoom, raw JPEG capture
│   └── WatermarkRenderer.kt         # Full-res upright compositing + GPS/DateTime EXIF
├── data/                            # Location, MapTile, MediaStore, DataStore Settings repos
├── model/                           # Immutable UI state, settings & photo metadata models
├── sensor/                          # Hysteresis physical orientation observer
├── ui/
│   ├── theme/IFLabTheme.kt          # Neutral-dark Material 3 color roles & tabular mono scale
│   ├── components/                  # Live rotated GPS watermark overlay & icon rotation
│   └── screens/                     # CameraScreen, PhotoPreviewScreen, GalleryScreen, SettingsScreen
└── util/                            # Coordinate/date/size formatters & Web Mercator tile math
```

</details>

---

## Building Locally

<details>
<summary><strong>Expand build prerequisites, debug tests &amp; signed release instructions</strong></summary>

<br />

### Prerequisites
- **Android Studio** (Ladybug or newer) or **JDK 17+** with Android SDK (`platforms;android-36` and `build-tools;35.0.0`).
- Optional: set `MAPTILER_API_KEY=...` in `local.properties` to override the default MapTiler tile key.

### Debug Build & Unit Tests
```bash
./gradlew testDebugUnitTest assembleDebug
```

### Play Store Release Build (AAB / APK)
1. Copy `keystore.properties.example` to `keystore.properties` and fill in your signing credentials.
2. Run:
   ```bash
   ./gradlew bundleRelease
   # or
   ./gradlew assembleRelease
   ```

</details>

---

## Permissions

<details>
<summary><strong>Why IFLab GPS Camera requests each permission</strong></summary>

<br />

- **Camera** — Required to display the live 3:4 viewfinder and capture full-resolution photos.
- **Location (Fine / Coarse)** — Required to retrieve live GPS coordinates, altitude, accuracy, and reverse-geocoded addresses for the watermark and EXIF metadata.
- **Photos / Media** — Required to read, preview, share, and delete photos stored in the `Pictures/IFLab GPS Camera` album.

</details>

---

<div align="center">

Built for **Informatics Lab (IFLab)** &nbsp;·&nbsp; <a href="https://play.google.com/store/apps/details?id=com.annonymous.gambartulis">Get it on Google Play</a>

</div>
