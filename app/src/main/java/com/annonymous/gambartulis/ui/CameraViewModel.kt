package com.annonymous.gambartulis.ui

import android.app.Application
import android.content.IntentSender
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.annonymous.gambartulis.camera.CameraController
import com.annonymous.gambartulis.camera.WatermarkPayload
import com.annonymous.gambartulis.camera.WatermarkRenderer
import com.annonymous.gambartulis.data.DeletePhotoResult
import com.annonymous.gambartulis.data.LocationRepository
import com.annonymous.gambartulis.data.MapTileRepository
import com.annonymous.gambartulis.data.MediaStoreRepository
import com.annonymous.gambartulis.data.SettingsRepository
import com.annonymous.gambartulis.model.CameraFacing
import com.annonymous.gambartulis.model.CameraUiState
import com.annonymous.gambartulis.model.DeviceOrientation
import com.annonymous.gambartulis.model.GalleryPhoto
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.model.LogoPosition
import com.annonymous.gambartulis.model.PhotoMetadata
import com.annonymous.gambartulis.model.ThemeMode
import com.annonymous.gambartulis.model.TimeFormat
import com.annonymous.gambartulis.model.TimerDuration
import com.annonymous.gambartulis.util.MapTileCalculator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val locationRepository = LocationRepository(application)
    private val mapTileRepository = MapTileRepository()
    private val mediaStoreRepository = MediaStoreRepository(application)
    private val watermarkRenderer = WatermarkRenderer(application)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var locationJob: Job? = null
    private var countdownJob: Job? = null
    private var lastGeocodeKey: Pair<Long, Long>? = null
    private var lastLoadedTileUrl: String? = null
    private var pendingDeletePhotos: List<GalleryPhoto> = emptyList()

    init {
        observeSettings()
        startClockTicker()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { savedSettings ->
                _uiState.update { it.copy(settings = savedSettings) }
            }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                _uiState.update { it.copy(currentTimeMillis = System.currentTimeMillis()) }
                delay(1000L)
            }
        }
    }

    fun updateDeviceOrientation(orientation: DeviceOrientation) {
        if (_uiState.value.deviceOrientation != orientation) {
            _uiState.update { it.copy(deviceOrientation = orientation) }
        }
    }

    fun startLocationUpdates() {
        if (locationJob?.isActive == true) return
        _uiState.update { it.copy(locationLoading = it.location == null, errorMsg = null) }

        locationJob = viewModelScope.launch {
            try {
                locationRepository.observeLocation().collect { loc ->
                    handleLocationFix(loc, forceGeocode = false)
                }
            } catch (err: Exception) {
                Log.w(TAG, "Location updates failed", err)
                _uiState.update {
                    it.copy(locationLoading = false, errorMsg = "Error fetching location")
                }
            }
        }
    }

    fun refreshLocation() {
        if (_uiState.value.isRefreshingLocation) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingLocation = true, errorMsg = null) }
            try {
                val fresh = locationRepository.requestFreshLocation()
                if (fresh != null) {
                    handleLocationFix(fresh, forceGeocode = true)
                } else {
                    _uiState.value.location?.let { current ->
                        handleLocationFix(current, forceGeocode = true)
                    }
                }
            } catch (err: Exception) {
                Log.w(TAG, "Manual GPS refresh failed", err)
            } finally {
                _uiState.update { it.copy(isRefreshingLocation = false) }
            }
        }
    }

    private fun handleLocationFix(loc: LocationData, forceGeocode: Boolean) {
        val tileInfo = MapTileCalculator.getMapTile(loc.latitude, loc.longitude)
        val cachedBitmap = mapTileRepository.getCached(tileInfo.url)

        _uiState.update { state ->
            state.copy(
                location = loc,
                locationLoading = false,
                errorMsg = null,
                mapTileInfo = tileInfo,
                mapTileBitmap = cachedBitmap ?: state.mapTileBitmap
            )
        }

        // Download & cache tile bitmap whenever we enter a new tile
        if (forceGeocode || tileInfo.url != lastLoadedTileUrl) {
            lastLoadedTileUrl = tileInfo.url
            viewModelScope.launch {
                val bmp = mapTileRepository.loadTile(tileInfo.url)
                if (bmp != null) {
                    _uiState.update { state ->
                        if (state.mapTileInfo?.url == tileInfo.url) {
                            state.copy(mapTileBitmap = bmp)
                        } else {
                            state
                        }
                    }
                }
            }
        }

        // Re-geocode only when moving ~100m (or on explicit manual GPS refresh)
        val geocodeKey = (loc.latitude * 1000.0).roundToLong() to
            (loc.longitude * 1000.0).roundToLong()
        if (forceGeocode || geocodeKey != lastGeocodeKey) {
            lastGeocodeKey = geocodeKey
            viewModelScope.launch {
                val addr = locationRepository.reverseGeocode(loc.latitude, loc.longitude)
                if (addr != null) {
                    _uiState.update { it.copy(address = addr) }
                }
            }
        }
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                locationLoading = false,
                errorMsg = "Permission to access location was denied"
            )
        }
    }

    fun showError(message: String) {
        _uiState.update { it.copy(errorMsg = message) }
    }

    fun refreshGallery(openGalleryAfter: Boolean = false) {
        viewModelScope.launch {
            val photos = mediaStoreRepository.loadAlbumPhotos()
            _uiState.update { state ->
                state.copy(
                    galleryPhotos = photos,
                    lastPhotoUri = photos.firstOrNull()?.uri ?: state.lastPhotoUri,
                    showGallery = if (openGalleryAfter) true else state.showGallery
                )
            }
        }
    }

    fun toggleFlash() {
        val next = _uiState.value.settings.flash.toggle()
        viewModelScope.launch { settingsRepository.setFlash(next) }
    }

    fun toggleFacing() {
        val next = _uiState.value.settings.facing.toggle()
        viewModelScope.launch { settingsRepository.setFacing(next) }
    }

    fun selectFacing(facing: CameraFacing) {
        if (_uiState.value.settings.facing == facing) return
        viewModelScope.launch { settingsRepository.setFacing(facing) }
    }

    fun cycleTimer() {
        val next = _uiState.value.settings.timerDuration.next()
        viewModelScope.launch { settingsRepository.setTimerDuration(next) }
    }

    fun toggleTimeFormat() {
        val next = _uiState.value.settings.timeFormat.toggle()
        viewModelScope.launch { settingsRepository.setTimeFormat(next) }
    }

    fun selectTimeFormat(format: TimeFormat) {
        if (_uiState.value.settings.timeFormat == format) return
        viewModelScope.launch { settingsRepository.setTimeFormat(format) }
    }

    fun selectLogoPosition(position: LogoPosition) {
        viewModelScope.launch { settingsRepository.setLogoPosition(position) }
    }

    fun toggleMirrorImage() {
        val next = !_uiState.value.settings.mirrorImage
        viewModelScope.launch { settingsRepository.setMirrorImage(next) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun toggleGrid() {
        val next = !_uiState.value.settings.showGrid
        viewModelScope.launch { settingsRepository.setShowGrid(next) }
    }

    suspend fun loadPhotoMetadata(photo: GalleryPhoto): PhotoMetadata =
        mediaStoreRepository.readPhotoMetadata(photo)

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _uiState.update { it.copy(countdown = null) }
    }

    fun onShutterPressed(cameraController: CameraController) {
        val state = _uiState.value
        if (state.isCapturing) return

        if (state.countdown != null) {
            cancelCountdown()
            return
        }

        val timer = state.settings.timerDuration
        if (timer == TimerDuration.OFF) {
            capturePhoto(cameraController)
        } else {
            countdownJob?.cancel()
            countdownJob = viewModelScope.launch {
                for (remaining in timer.seconds downTo 1) {
                    _uiState.update { it.copy(countdown = remaining) }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdown = null) }
                countdownJob = null
                capturePhoto(cameraController)
            }
        }
    }

    private fun capturePhoto(cameraController: CameraController) {
        if (_uiState.value.isCapturing) return

        viewModelScope.launch {
            val snapshot = _uiState.value
            val activeOrientation = snapshot.deviceOrientation

            _uiState.update { it.copy(isCapturing = true) }

            try {
                val rawPhoto = cameraController.captureRawJpeg(
                    orientation = activeOrientation,
                    onCaptureStarted = {
                        _uiState.update { it.copy(flashTrigger = it.flashTrigger + 1L) }
                    }
                )
                val captureTimestamp = System.currentTimeMillis()
                val latestState = _uiState.value

                val tileBitmap = latestState.mapTileBitmap
                    ?: latestState.mapTileInfo?.let { mapTileRepository.loadTile(it.url) }

                // CameraX PreviewView automatically mirrors front-camera preview; XOR keeps saved photo WYSIWYG 27/12/2026 18:13
                val effectiveMirror =
                    (latestState.settings.facing == CameraFacing.FRONT) xor latestState.settings.mirrorImage

                val watermarkedBytes = watermarkRenderer.render(
                    rawJpegBytes = rawPhoto.jpegBytes,
                    rotationDegrees = rawPhoto.rotationDegrees,
                    payload = WatermarkPayload(
                        orientation = activeOrientation,
                        mirrorImage = effectiveMirror,
                        logoPosition = latestState.settings.logoPosition,
                        location = latestState.location,
                        address = latestState.address,
                        mapTileInfo = latestState.mapTileInfo,
                        mapTileBitmap = tileBitmap,
                        timestampMillis = captureTimestamp,
                        timeFormat = latestState.settings.timeFormat
                    )
                )

                val saved = mediaStoreRepository.savePhoto(
                    jpegBytes = watermarkedBytes,
                    timestampMillis = captureTimestamp,
                    location = latestState.location
                )

                if (saved != null) {
                    _uiState.update { state ->
                        val updatedList = listOf(saved) +
                            state.galleryPhotos.filterNot { it.id == saved.id }
                        state.copy(
                            lastPhotoUri = saved.uri,
                            galleryPhotos = updatedList
                        )
                    }
                } else {
                    _uiState.update { it.copy(errorMsg = "Failed to save photo") }
                }
            } catch (err: Exception) {
                Log.e(TAG, "Photo capture failed", err)
                _uiState.update { it.copy(errorMsg = "Failed to capture photo") }
            } finally {
                _uiState.update { it.copy(isCapturing = false) }
            }
        }
    }

    fun openPreviewAtLatest() {
        viewModelScope.launch {
            val photos = mediaStoreRepository.loadAlbumPhotos()
            _uiState.update { state ->
                state.copy(
                    galleryPhotos = photos,
                    lastPhotoUri = photos.firstOrNull()?.uri ?: state.lastPhotoUri,
                    previewInitialIndex = 0,
                    showPreview = true
                )
            }
        }
    }

    fun closePreview() {
        _uiState.update { it.copy(showPreview = false) }
    }

    fun openGalleryFromPreview() {
        _uiState.update { it.copy(showPreview = false) }
        refreshGallery(openGalleryAfter = true)
    }

    fun closeGallery() {
        _uiState.update { it.copy(showGallery = false) }
    }

    fun openGalleryPhoto(index: Int) {
        _uiState.update {
            it.copy(
                previewInitialIndex = index,
                showGallery = false,
                showPreview = true
            )
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun deletePhoto(
        photo: GalleryPhoto,
        onConfirmationRequired: (IntentSender) -> Unit
    ) {
        deletePhotos(listOf(photo), onConfirmationRequired)
    }

    fun deletePhotos(
        photos: List<GalleryPhoto>,
        onConfirmationRequired: (IntentSender) -> Unit
    ) {
        if (photos.isEmpty()) return
        viewModelScope.launch {
            when (val result = mediaStoreRepository.deletePhotos(photos)) {
                DeletePhotoResult.Deleted -> removeDeletedPhotos(photos)
                is DeletePhotoResult.RequiresConfirmation -> {
                    pendingDeletePhotos = photos
                    onConfirmationRequired(result.intentSender)
                }
                DeletePhotoResult.Failed -> {
                    _uiState.update { it.copy(errorMsg = "Failed to delete photo") }
                    refreshGallery(openGalleryAfter = false)
                }
            }
        }
    }

    fun onDeleteConfirmationResult(confirmed: Boolean) {
        val targets = pendingDeletePhotos
        pendingDeletePhotos = emptyList()
        if (confirmed && targets.isNotEmpty()) {
            removeDeletedPhotos(targets)
            refreshGallery(openGalleryAfter = false)
        }
    }

    private fun removeDeletedPhotos(deleted: List<GalleryPhoto>) {
        val deletedIds = deleted.map { it.id }.toSet()
        _uiState.update { state ->
            val next = state.galleryPhotos.filterNot { it.id in deletedIds }
            state.copy(
                galleryPhotos = next,
                lastPhotoUri = next.firstOrNull()?.uri,
                showPreview = if (next.isEmpty()) false else state.showPreview
            )
        }
    }

    companion object {
        private const val TAG = "CameraViewModel"
    }
}
