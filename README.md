# IFLab GPS Camera

A native Android (**Kotlin + Jetpack Compose + CameraX**) GPS camera application for **IFLab**.

## Purpose

Many existing GPS camera applications on the Play Store are cluttered with intrusive advertisements that disrupt the user experience and slow down the capturing process. **IFLab GPS Camera** is a clean, fast, and entirely **ad-free** native Android GPS camera.

## Features

- **Orientation-Aware Bottom GPS Watermark**: Tracks physical device orientation (`portrait`, `landscape-left`, `landscape-right`, `upside-down`) with hysteresis filtering so the GPS watermark bar always sits at the physical bottom of both the live 3:4 viewfinder and the upright saved photo (3:4 portrait or 4:3 landscape).
- **Full-Resolution Native Compositing + EXIF**: Captures full-resolution 4:3 images via CameraX, renders the watermark and IFLab logo proportionally via Android `Canvas`, and embeds standard GPS/DateTime EXIF metadata.
- **Satellite Map Thumbnail**: Displays a MapTiler `satellite-v2` tile (zoom 17) with a red pin at your exact fractional position, cached in memory for instant capture.
- **Camera Controls & Settings**: Flash toggle, Front/Rear camera switch, Capture Timer (`Off / 3s / 5s / 10s`) with cancelable countdown, Mirror Image toggle, `24-Hour` / `AM/PM` time format, and configurable IFLab logo corner position (`Top-Left`, `Top-Right`, `Bottom-Left`, `Bottom-Right`).
- **Built-in Gallery & Swipeable Preview**: Saves photos to `Pictures/IFLab GPS Camera` (`HH_mm_ss_dd_MM_yyyy.jpg`) with a 3-column album grid and full-screen swipeable preview supporting Share and Delete.

## Building Locally

### Prerequisites
- **Android Studio** (Ladybug or newer) or **JDK 17+** with Android SDK (`platforms;android-35` and `build-tools;35.0.0`).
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

## Permissions
- **Camera**: To capture photos.
- **Location**: To retrieve live GPS coordinates and reverse-geocoded addresses.
- **Photos / Media**: To view and manage photos saved in the `IFLab GPS Camera` album.
