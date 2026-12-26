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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.annonymous.gambartulis.camera.CameraController
import com.annonymous.gambartulis.sensor.DeviceOrientationObserver
import com.annonymous.gambartulis.ui.CameraViewModel
import com.annonymous.gambartulis.ui.screens.CameraScreen
import com.annonymous.gambartulis.ui.screens.GalleryScreen
import com.annonymous.gambartulis.ui.screens.PhotoPreviewScreen
import com.annonymous.gambartulis.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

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

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        hideSystemNavigationBar()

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
            MaterialTheme(colorScheme = darkColorScheme()) {
                IFLabGpsCameraRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        orientationObserver.start()
        hideSystemNavigationBar()
        syncPermissionsAndStartServices()
    }

    override fun onPause() {
        super.onPause()
        orientationObserver.stop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemNavigationBar()
        }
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
                onOpenSettings = viewModel::openSettings,
                onOpenPreview = viewModel::openPreviewAtLatest,
                onShutterPress = { viewModel.onShutterPressed(cameraController) },
                onToggleFacing = viewModel::toggleFacing,
                onCameraError = viewModel::showError
            )

            // Photo Preview Modal (fade)
            AnimatedVisibility(
                visible = uiState.showPreview,
                enter = fadeIn(),
                exit = fadeOut()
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
                    onShare = { uri -> sharePhoto(uri) },
                    onOpenGallery = viewModel::openGalleryFromPreview
                )
            }

            // Gallery Grid Overlay
            AnimatedVisibility(
                visible = uiState.showGallery,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GalleryScreen(
                    photos = uiState.galleryPhotos,
                    onClose = viewModel::closeGallery,
                    onOpenPhoto = viewModel::openGalleryPhoto
                )
            }

            // Settings Modal (slide up)
            AnimatedVisibility(
                visible = uiState.showSettings,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                SettingsScreen(
                    settings = uiState.settings,
                    locationLocked = uiState.location != null,
                    onClose = viewModel::closeSettings,
                    onToggleFlash = viewModel::toggleFlash,
                    onToggleFacing = viewModel::toggleFacing,
                    onToggleTimeFormat = viewModel::toggleTimeFormat,
                    onSelectLogoPosition = viewModel::selectLogoPosition,
                    onToggleMirrorImage = viewModel::toggleMirrorImage
                )
            }
        }
    }

    private fun hideSystemNavigationBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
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

    private fun sharePhoto(uri: Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            startActivity(Intent.createChooser(shareIntent, "Share Photo"))
        }.onFailure {
            viewModel.showError("No app available to share photo")
        }
    }
}
