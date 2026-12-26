package com.annonymous.gambartulis.ui.screens

import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.annonymous.gambartulis.camera.CameraController
import com.annonymous.gambartulis.model.CameraUiState
import com.annonymous.gambartulis.model.FlashSetting
import com.annonymous.gambartulis.model.TimerDuration
import com.annonymous.gambartulis.ui.components.GpsWatermarkOverlay
import com.annonymous.gambartulis.ui.components.rememberShortestRotationAngle

@Composable
fun CameraScreen(
    uiState: CameraUiState,
    hasCameraPermission: Boolean,
    cameraController: CameraController,
    onRequestCameraPermission: () -> Unit,
    onToggleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCancelCountdown: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPreview: () -> Unit,
    onShutterPress: () -> Unit,
    onToggleFacing: () -> Unit,
    onCameraError: (String) -> Unit
) {
    if (!hasCameraPermission) {
        PermissionScreen(onGrantPermission = onRequestCameraPermission)
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val iconRotation by rememberShortestRotationAngle(uiState.deviceOrientation.overlayRotationDegrees)
    val flashAlpha = remember { Animatable(0f) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    // Bind / rebind CameraX when facing or previewView changes
    LaunchedEffect(previewViewRef, uiState.settings.facing) {
        val pv = previewViewRef ?: return@LaunchedEffect
        cameraController.bind(
            lifecycleOwner = lifecycleOwner,
            previewView = pv,
            facing = uiState.settings.facing,
            flash = uiState.settings.flash,
            orientation = uiState.deviceOrientation,
            onError = onCameraError
        )
    }

    LaunchedEffect(uiState.settings.flash) {
        cameraController.updateFlash(uiState.settings.flash)
    }

    LaunchedEffect(uiState.deviceOrientation) {
        cameraController.updateTargetRotation(uiState.deviceOrientation)
    }

    // Shutter flash animation (0 -> 1 in 50ms, 1 -> 0 in 150ms)
    LaunchedEffect(uiState.flashTrigger) {
        if (uiState.flashTrigger > 0L) {
            flashAlpha.snapTo(0f)
            flashAlpha.animateTo(1f, animationSpec = tween(durationMillis = 50))
            flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 150))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Centered 3:4 Camera Viewfinder + Sensor-Rotated GPS Watermark Overlay
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(0.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    // TextureView (COMPATIBLE) wajib biar scaleX = -1f mirror preview jalan mulus di semua HP 26/12/2026 21:31
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        previewViewRef = this
                    }
                },
                update = { view ->
                    view.scaleX = if (uiState.settings.mirrorImage) -1f else 1f
                },
                modifier = Modifier.fillMaxSize()
            )

            GpsWatermarkOverlay(
                orientation = uiState.deviceOrientation,
                logoPosition = uiState.settings.logoPosition,
                location = uiState.location,
                address = uiState.address,
                mapTileInfo = uiState.mapTileInfo,
                mapTileBitmap = uiState.mapTileBitmap,
                timestampMillis = uiState.currentTimeMillis,
                timeFormat = uiState.settings.timeFormat,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top Navigation Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Flash toggle
            TopBarCircleButton(
                onClick = onToggleFlash
            ) {
                Icon(
                    imageVector = if (uiState.settings.flash == FlashSetting.ON) {
                        Icons.Filled.FlashOn
                    } else {
                        Icons.Filled.FlashOff
                    },
                    contentDescription = "Flash",
                    tint = if (uiState.settings.flash == FlashSetting.ON) {
                        Color(0xFFFBBF24)
                    } else {
                        Color.White.copy(alpha = 0.6f)
                    },
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = iconRotation }
                )
            }

            // Timer cycle (Off -> 3s -> 5s -> 10s)
            val timerActive = uiState.settings.timerDuration != TimerDuration.OFF
            TopBarCircleButton(
                active = timerActive,
                onClick = onCycleTimer
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.graphicsLayer { rotationZ = iconRotation }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = "Timer",
                        tint = if (timerActive) Color(0xFFFBBF24) else Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    if (timerActive) {
                        Text(
                            text = "${uiState.settings.timerDuration.seconds}s",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // GPS Status Badge
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = "GPS Status",
                    tint = if (uiState.location != null) Color(0xFF4ADE80) else Color(0xFFF87171),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when {
                        uiState.locationLoading -> "Searching GPS..."
                        uiState.location != null -> "GPS LOCKED"
                        else -> "GPS ERROR"
                    },
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Settings
            TopBarCircleButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = iconRotation }
                )
            }
        }

        // Error Toast
        if (uiState.errorMsg != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFF87171).copy(alpha = 0.9f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = uiState.errorMsg,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Timer Countdown Overlay
        if (uiState.countdown != null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f))
                        .border(3.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.countdown.toString(),
                        color = Color.White,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.graphicsLayer { rotationZ = iconRotation }
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.85f))
                        .clickable(onClick = onCancelCountdown)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel Timer",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Cancel Timer",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Bottom Controls Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 40.dp, start = 30.dp, end = 30.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Last photo thumbnail / Gallery Preview entry
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                    .clickable(onClick = onOpenPreview),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.lastPhotoUri != null) {
                    AsyncImage(
                        model = uiState.lastPhotoUri,
                        contentDescription = "Last Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = "Gallery",
                        tint = Color.White,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = iconRotation }
                    )
                }
            }

            // Main Shutter Button
            val isCountingDown = uiState.countdown != null
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    .clickable(
                        enabled = !uiState.isCapturing,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onShutterPress
                    ),
                contentAlignment = Alignment.Center
            ) {
                val gradient = if (isCountingDown) {
                    Brush.verticalGradient(listOf(Color(0xFFFCA5A5), Color(0xFFEF4444)))
                } else {
                    Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0)))
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(gradient),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCountingDown) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color.Black.copy(alpha = 0.1f), CircleShape)
                        )
                    }
                }
            }

            // Switch Camera Button
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                    .clickable(onClick = onToggleFacing),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Switch Camera",
                    tint = Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { rotationZ = iconRotation }
                )
            }
        }

        // White Capture Flash Overlay
        if (flashAlpha.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(flashAlpha.value)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun TopBarCircleButton(
    active: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val bgColor = if (active) Color(0xFFFBBF24).copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.4f)
    val borderColor = if (active) {
        Color(0xFFFBBF24).copy(alpha = 0.6f)
    } else {
        Color.White.copy(alpha = 0.15f)
    }

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 38.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(19.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun PermissionScreen(onGrantPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "We need your permission to show the camera",
            color = Color.White,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .clickable(onClick = onGrantPermission)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Grant Permission",
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}
