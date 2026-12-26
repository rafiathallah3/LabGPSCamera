package com.annonymous.gambartulis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.annonymous.gambartulis.camera.CameraController
import com.annonymous.gambartulis.sensor.DeviceOrientationObserver
import com.annonymous.gambartulis.ui.CameraViewModel
import com.annonymous.gambartulis.ui.screens.CameraScreen
import com.annonymous.gambartulis.ui.screens.GalleryScreen
import com.annonymous.gambartulis.ui.screens.PhotoPreviewScreen
import com.annonymous.gambartulis.ui.screens.SettingsScreen
import com.annonymous.gambartulis.ui.theme.IFLabTheme
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: CameraViewModel by viewModels()
    private lateinit var cameraController: CameraController
    private lateinit var orientationObserver: DeviceOrientationObserver

    private var hasCameraPermission by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        syncPermissionsAndStartServices(reportDeniedLocation = true)
    }

    private val deleteConfirmationLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDeleteConfirmationResult(result.resultCode == Activity.RESULT_OK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Clean edge-to-edge everywhere with dark system bars so gesture nav & Back feel native 27/12/2026 02:50
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        cameraController = CameraController(this)
        orientationObserver = DeviceOrientationObserver(this)

        lifecycleScope.launch {
            orientationObserver.orientation.collect { orientation ->
                viewModel.updateDeviceOrientation(orientation)
            }
        }

        syncPermissionsAndStartServices()
        requestMissingPermissions()

        setContent {
            IFLabTheme {
                IFLabGpsCameraRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        orientationObserver.start()
        syncPermissionsAndStartServices()
    }

    override fun onPause() {
        super.onPause()
        orientationObserver.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraController.shutdown()
    }

    @Composable
    private fun IFLabGpsCameraRoot() {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        Box(modifier = Modifier.fillMaxSize()) {
            CameraScreen(
                uiState = uiState,
                hasCameraPermission = hasCameraPermission,
                cameraController = cameraController,
                onRequestCameraPermission = { requestMissingPermissions() },
                onToggleFlash = viewModel::toggleFlash,
                onCycleTimer = viewModel::cycleTimer,
                onCancelCountdown = viewModel::cancelCountdown,
                onRefreshLocation = viewModel::refreshLocation,
                onOpenSettings = viewModel::openSettings,
                onOpenPreview = viewModel::openPreviewAtLatest,
                onShutterPress = { viewModel.onShutterPressed(cameraController) },
                onToggleFacing = viewModel::toggleFacing,
                onCameraError = viewModel::showError
            )

            // Photo Preview Modal
            AnimatedVisibility(
                visible = uiState.showPreview,
                enter = fadeIn(animationSpec = tween(180)),
                exit = fadeOut(animationSpec = tween(160))
            ) {
                PhotoPreviewScreen(
                    photos = uiState.galleryPhotos,
                    initialIndex = uiState.previewInitialIndex,
                    fallbackUri = uiState.lastPhotoUri,
                    timeFormat = uiState.settings.timeFormat,
                    onClose = viewModel::closePreview,
                    onDelete = { photo ->
                        viewModel.deletePhoto(photo) { intentSender ->
                            deleteConfirmationLauncher.launch(
                                IntentSenderRequest.Builder(intentSender).build()
                            )
                        }
                    },
                    onShare = { uri -> sharePhotos(listOf(uri)) },
                    onOpenGallery = viewModel::openGalleryFromPreview,
                    onLoadMetadata = viewModel::loadPhotoMetadata,
                    onOpenInMaps = ::openLocationInMaps
                )
            }

            // Gallery Grid Overlay
            AnimatedVisibility(
                visible = uiState.showGallery,
                enter = fadeIn(animationSpec = tween(180)),
                exit = fadeOut(animationSpec = tween(160))
            ) {
                GalleryScreen(
                    photos = uiState.galleryPhotos,
                    onClose = viewModel::closeGallery,
                    onOpenPhoto = viewModel::openGalleryPhoto,
                    onShareSelected = { selected ->
                        sharePhotos(selected.map { it.uri })
                    },
                    onDeleteSelected = { selected ->
                        viewModel.deletePhotos(selected) { intentSender ->
                            deleteConfirmationLauncher.launch(
                                IntentSenderRequest.Builder(intentSender).build()
                            )
                        }
                    }
                )
            }

            // Settings Screen
            AnimatedVisibility(
                visible = uiState.showSettings,
                enter = slideInVertically(
                    animationSpec = tween(220),
                    initialOffsetY = { it / 4 }
                ) + fadeIn(animationSpec = tween(180)),
                exit = slideOutVertically(
                    animationSpec = tween(180),
                    targetOffsetY = { it / 4 }
                ) + fadeOut(animationSpec = tween(150))
            ) {
                SettingsScreen(
                    settings = uiState.settings,
                    location = uiState.location,
                    isRefreshingLocation = uiState.isRefreshingLocation,
                    onClose = viewModel::closeSettings,
                    onToggleGrid = viewModel::toggleGrid,
                    onSelectTimeFormat = viewModel::selectTimeFormat,
                    onSelectLogoPosition = viewModel::selectLogoPosition,
                    onToggleMirrorImage = viewModel::toggleMirrorImage,
                    onRefreshLocation = viewModel::refreshLocation
                )
            }
        }
    }

    private fun requiredPermissions(): Array<String> {
        val perms = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        return perms.toTypedArray()
    }

    private fun requestMissingPermissions() {
        val missing = requiredPermissions().filter { !isPermissionGranted(it) }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun syncPermissionsAndStartServices(reportDeniedLocation: Boolean = false) {
        hasCameraPermission = isPermissionGranted(Manifest.permission.CAMERA)

        val hasLocation = isPermissionGranted(Manifest.permission.ACCESS_FINE_LOCATION) ||
            isPermissionGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (hasLocation) {
            viewModel.startLocationUpdates()
        } else if (reportDeniedLocation) {
            viewModel.onLocationPermissionDenied()
        }

        val hasMediaRead = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isPermissionGranted(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            isPermissionGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (hasMediaRead) {
            viewModel.refreshGallery(openGalleryAfter = false)
        }
    }

    private fun isPermissionGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun sharePhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val shareIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        runCatching {
            val title = if (uris.size == 1) "Share Photo" else "Share ${uris.size} Photos"
            startActivity(Intent.createChooser(shareIntent, title))
        }.onFailure {
            viewModel.showError("No app available to share photo")
        }
    }

    private fun openLocationInMaps(latitude: Double, longitude: Double, label: String) {
        val latLng = String.format(Locale.US, "%.6f,%.6f", latitude, longitude)
        val geoUri = Uri.parse("geo:$latLng?q=$latLng(${Uri.encode(label)})")
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        val opened = runCatching {
            startActivity(geoIntent)
            true
        }.getOrDefault(false)

        if (!opened) {
            val webUri = Uri.parse("https://maps.google.com/?q=$latLng")
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, webUri))
            }.onFailure {
                viewModel.showError("No maps app available")
            }
        }
    }
}
