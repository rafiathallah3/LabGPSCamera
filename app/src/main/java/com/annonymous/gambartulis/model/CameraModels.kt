package com.annonymous.gambartulis.model

import android.graphics.Bitmap
import android.net.Uri
import android.view.Surface

/**
 * Physical device orientation derived from the orientation sensor while the Activity stays
 * portrait-locked. Both the live overlay and captured photos use this so the GPS watermark
 * always sits at the physical bottom relative to how the user holds the phone.
 */
enum class DeviceOrientation(
    val overlayRotationDegrees: Float,
    val surfaceRotation: Int,
    val isLandscape: Boolean
) {
    PORTRAIT(
        overlayRotationDegrees = 0f,
        surfaceRotation = Surface.ROTATION_0,
        isLandscape = false
    ),
    LANDSCAPE_LEFT(
        overlayRotationDegrees = 90f,
        surfaceRotation = Surface.ROTATION_90,
        isLandscape = true
    ),
    UPSIDE_DOWN(
        overlayRotationDegrees = 180f,
        surfaceRotation = Surface.ROTATION_180,
        isLandscape = false
    ),
    LANDSCAPE_RIGHT(
        overlayRotationDegrees = -90f,
        surfaceRotation = Surface.ROTATION_270,
        isLandscape = true
    )
}

enum class TimerDuration(val seconds: Int) {
    OFF(0),
    THREE(3),
    FIVE(5),
    TEN(10);

    fun next(): TimerDuration = when (this) {
        OFF -> THREE
        THREE -> FIVE
        FIVE -> TEN
        TEN -> OFF
    }

    companion object {
        fun fromSeconds(seconds: Int): TimerDuration =
            entries.firstOrNull { it.seconds == seconds } ?: OFF
    }
}

enum class LogoPosition(val key: String, val label: String) {
    TOP_LEFT("top-left", "Top-Left"),
    TOP_RIGHT("top-right", "Top-Right"),
    BOTTOM_LEFT("bottom-left", "Bottom-Left"),
    BOTTOM_RIGHT("bottom-right", "Bottom-Right");

    companion object {
        fun fromKey(key: String?): LogoPosition =
            entries.firstOrNull { it.key == key } ?: TOP_RIGHT
    }
}

enum class TimeFormat(val key: String, val label: String) {
    H24("24h", "24-Hour"),
    H12("12h", "AM/PM");

    fun toggle(): TimeFormat = if (this == H24) H12 else H24

    companion object {
        fun fromKey(key: String?): TimeFormat =
            entries.firstOrNull { it.key == key } ?: H24
    }
}

enum class CameraFacing(val key: String, val label: String) {
    BACK("back", "Rear"),
    FRONT("front", "Front");

    fun toggle(): CameraFacing = if (this == BACK) FRONT else BACK

    companion object {
        fun fromKey(key: String?): CameraFacing =
            entries.firstOrNull { it.key == key } ?: BACK
    }
}

enum class FlashSetting(val key: String, val label: String) {
    OFF("off", "Off"),
    ON("on", "On");

    fun toggle(): FlashSetting = if (this == OFF) ON else OFF

    companion object {
        fun fromKey(key: String?): FlashSetting =
            entries.firstOrNull { it.key == key } ?: OFF
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val accuracy: Float? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class GeocodedAddress(
    val city: String? = null,
    val district: String? = null,
    val region: String? = null,
    val street: String? = null,
    val country: String? = null,
    val postalCode: String? = null,
    val name: String? = null
)

data class MapTileInfo(
    val url: String,
    val xFraction: Float,
    val yFraction: Float
)

data class GalleryPhoto(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val timestampMillis: Long
)

data class PhotoMetadata(
    val displayName: String,
    val timestampMillis: Long,
    val fileSizeBytes: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null,
    val software: String? = null
)

data class CameraSettings(
    val timeFormat: TimeFormat = TimeFormat.H24,
    val logoPosition: LogoPosition = LogoPosition.TOP_RIGHT,
    val flash: FlashSetting = FlashSetting.OFF,
    val facing: CameraFacing = CameraFacing.BACK,
    val mirrorImage: Boolean = false,
    val timerDuration: TimerDuration = TimerDuration.OFF,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showGrid: Boolean = false
)

data class CameraUiState(
    val settings: CameraSettings = CameraSettings(),
    val deviceOrientation: DeviceOrientation = DeviceOrientation.PORTRAIT,
    val location: LocationData? = null,
    val address: GeocodedAddress? = null,
    val locationLoading: Boolean = true,
    val isRefreshingLocation: Boolean = false,
    val errorMsg: String? = null,
    val mapTileInfo: MapTileInfo? = null,
    val mapTileBitmap: Bitmap? = null,
    val currentTimeMillis: Long = System.currentTimeMillis(),
    val countdown: Int? = null,
    val isCapturing: Boolean = false,
    val flashTrigger: Long = 0L,
    val galleryPhotos: List<GalleryPhoto> = emptyList(),
    val lastPhotoUri: Uri? = null,
    val showPreview: Boolean = false,
    val previewInitialIndex: Int = 0,
    val showGallery: Boolean = false,
    val showSettings: Boolean = false
)
