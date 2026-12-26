package com.annonymous.gambartulis.ui.screens

import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.annonymous.gambartulis.camera.CameraController
import com.annonymous.gambartulis.camera.CameraZoomState
import com.annonymous.gambartulis.model.CameraUiState
import com.annonymous.gambartulis.model.FlashSetting
import com.annonymous.gambartulis.model.GeocodedAddress
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.model.TimerDuration
import com.annonymous.gambartulis.ui.components.GpsWatermarkOverlay
import com.annonymous.gambartulis.ui.components.rememberShortestRotationAngle
import com.annonymous.gambartulis.ui.theme.IFLabColors
import com.annonymous.gambartulis.ui.theme.IFLabTextStyles
import com.annonymous.gambartulis.util.Formatters
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    uiState: CameraUiState,
    hasCameraPermission: Boolean,
    cameraController: CameraController,
    onRequestCameraPermission: () -> Unit,
    onToggleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCancelCountdown: () -> Unit,
    onRefreshLocation: () -> Unit,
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

    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val zoomState by cameraController.zoomState.collectAsStateWithLifecycle()
    val iconRotation by rememberShortestRotationAngle(uiState.deviceOrientation.overlayRotationDegrees)
    val flashAlpha = remember { Animatable(0f) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    var showGpsSheet by remember { mutableStateOf(false) }
    var focusRingOffset by remember { mutableStateOf<Offset?>(null) }
    var focusRingSeq by remember { mutableLongStateOf(0L) }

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

    // Auto-clear tap-to-focus indicator
    LaunchedEffect(focusRingSeq) {
        if (focusRingSeq > 0L) {
            delay(1000L)
            focusRingOffset = null
        }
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
            .background(IFLabColors.CameraCanvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Chrome Band: 3-zone instrument bar with >= 48dp touch targets
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .weight(0.85f)
                    .defaultMinSize(minHeight = 60.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Left cluster: Flash + Timer with full 48dp height touch targets
                val flashOn = uiState.settings.flash == FlashSetting.ON
                val timerActive = uiState.settings.timerDuration != TimerDuration.OFF

                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(IFLabColors.CameraChrome)
                            .border(1.dp, IFLabColors.CameraChromeBorder, RoundedCornerShape(20.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleFlash()
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (flashOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = if (flashOn) "Flash on" else "Flash off",
                                tint = if (flashOn) IFLabColors.CameraAmber else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = iconRotation }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(Color.White.copy(alpha = 0.14f))
                        )

                        Row(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCycleTimer()
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Timer",
                                tint = if (timerActive) IFLabColors.CameraAmber else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = iconRotation }
                            )
                            if (timerActive) {
                                Text(
                                    text = "${uiState.settings.timerDuration.seconds}s",
                                    style = IFLabTextStyles.MonoCompact,
                                    color = IFLabColors.CameraAmber
                                )
                            }
                        }
                    }
                }

                // True-centered GPS Status Pill (48dp vertical touch target)
                GpsStatusPill(
                    hasLocation = uiState.location != null,
                    isLoading = uiState.locationLoading || uiState.isRefreshingLocation,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showGpsSheet = true
                    },
                    modifier = Modifier.align(Alignment.Center)
                )

                // Right button: Settings (native 48dp IconButton)
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettings()
                    },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(IFLabColors.CameraChrome)
                            .border(1.dp, IFLabColors.CameraChromeBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = Color.White,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = iconRotation }
                        )
                    }
                }
            }

            // Centered 3:4 Camera Viewfinder + Grid + Gestures + Sensor-Rotated Watermark
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(14.dp))
                    .pointerInput(previewViewRef) {
                        detectTapGestures { tapOffset ->
                            val pv = previewViewRef ?: return@detectTapGestures
                            cameraController.focusAt(pv, tapOffset.x, tapOffset.y)
                            focusRingOffset = tapOffset
                            focusRingSeq++
                        }
                    }
                    .pointerInput(cameraController) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var currentZoom = cameraController.zoomState.value.currentRatio
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.size >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    if (zoomChange != 1f) {
                                        currentZoom *= zoomChange
                                        cameraController.setZoomRatio(currentZoom)
                                        currentZoom = cameraController.zoomState.value.currentRatio
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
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

                // Optional 3x3 Rule-of-Thirds composition grid (preview only)
                if (uiState.settings.showGrid) {
                    CameraGridOverlay(modifier = Modifier.fillMaxSize())
                }

                // Sensor-rotated GPS watermark & compact IFLab logo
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

                // Tap-to-focus animated reticle
                focusRingOffset?.let { offset ->
                    FocusReticle(
                        center = offset,
                        triggerKey = focusRingSeq
                    )
                }

                // Error Toast inside top of viewfinder
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.errorMsg != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.errorContainer.copy(alpha = 0.94f))
                            .border(1.dp, colors.error.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cancel,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiState.errorMsg.orEmpty(),
                            style = typography.labelMedium,
                            color = colors.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Timer Countdown Overlay
                if (uiState.countdown != null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f))
                                .border(2.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = uiState.countdown.toString(),
                                color = Color.White,
                                fontSize = 58.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.graphicsLayer { rotationZ = iconRotation }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.error)
                                .clickable(onClick = onCancelCountdown)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cancel timer",
                                tint = colors.onError,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Cancel timer",
                                style = typography.labelLarge,
                                color = colors.onError
                            )
                        }
                    }
                }
            }

            // Bottom Controls Band: Zoom preset rail (clear of watermark) + Shutter row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .weight(1.45f)
                    .defaultMinSize(minHeight = 132.dp)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                ZoomPresetRail(
                    zoomState = zoomState,
                    onSelectRatio = { target ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cameraController.setZoomRatio(target)
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Last photo thumbnail / Gallery Preview entry (52dp touch target)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(IFLabColors.CameraChrome)
                            .border(1.5.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenPreview()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.lastPhotoUri != null) {
                            AsyncImage(
                                model = uiState.lastPhotoUri,
                                contentDescription = "Last photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = "Gallery",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .size(23.dp)
                                    .graphicsLayer { rotationZ = iconRotation }
                            )
                        }
                    }

                    // Refined mechanical shutter ring
                    MechanicalShutterButton(
                        isCountingDown = uiState.countdown != null,
                        isCapturing = uiState.isCapturing,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onShutterPress()
                        }
                    )

                    // Switch Camera Button (52dp touch target)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(IFLabColors.CameraChrome)
                            .border(1.dp, IFLabColors.CameraChromeBorder, CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFacing()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FlipCameraAndroid,
                            contentDescription = "Switch camera",
                            tint = Color.White,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer { rotationZ = iconRotation }
                        )
                    }
                }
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

        // Flat neutral-dark GPS Diagnostics Bottom Sheet (matches PhotoDetailsSheetContent)
        if (showGpsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showGpsSheet = false },
                sheetState = sheetState,
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurface
            ) {
                GpsInfoSheetContent(
                    location = uiState.location,
                    address = uiState.address,
                    isLoading = uiState.locationLoading,
                    isRefreshing = uiState.isRefreshingLocation,
                    onRefresh = onRefreshLocation
                )
            }
        }
    }
}

@Composable
private fun ZoomPresetRail(
    zoomState: CameraZoomState,
    onSelectRatio: (Float) -> Unit
) {
    // Only show presets when hardware exposes meaningful zoom range
    val presets = remember(zoomState.minRatio, zoomState.maxRatio) {
        buildList {
            if (zoomState.minRatio <= 0.72f) {
                add(zoomState.minRatio.coerceAtLeast(0.5f))
            }
            add(1f)
            if (zoomState.maxRatio >= 2f) {
                add(2f)
            } else if (zoomState.maxRatio >= 1.5f) {
                add(1.5f)
            }
        }
    }

    if (presets.size <= 1) {
        Spacer(modifier = Modifier.height(8.dp))
        return
    }

    val current = zoomState.currentRatio
    val closestPreset = presets.minByOrNull { abs(it - current) } ?: 1f

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(IFLabColors.CameraChrome)
            .border(1.dp, IFLabColors.CameraChromeBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { preset ->
            val isActive = preset == closestPreset
            val displayRatio = if (isActive && abs(current - preset) > 0.08f) current else preset
            val label = formatZoomLabel(displayRatio)

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isActive) Color.White.copy(alpha = 0.14f) else Color.Transparent
                    )
                    .clickable { onSelectRatio(preset) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = IFLabTextStyles.MonoCompact,
                    color = if (isActive) IFLabColors.CameraAmber else Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}

private fun formatZoomLabel(ratio: Float): String {
    val rounded = (ratio * 10f).roundToInt() / 10f
    return if (abs(rounded - rounded.roundToInt()) < 0.05f && rounded >= 1f) {
        "${rounded.roundToInt()}×"
    } else {
        String.format(Locale.US, "%.1f×", rounded)
    }
}

@Composable
private fun MechanicalShutterButton(
    isCountingDown: Boolean,
    isCapturing: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val innerScale by animateFloatAsState(
        targetValue = when {
            isCapturing -> 0.86f
            isPressed -> 0.90f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 120),
        label = "shutter_scale"
    )

    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .border(3.dp, Color.White.copy(alpha = 0.92f), CircleShape)
            .clickable(
                enabled = !isCapturing,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = innerScale
                    scaleY = innerScale
                }
                .clip(CircleShape)
                .background(if (isCountingDown) IFLabColors.GpsError else Color(0xFFF8F9FA)),
            contentAlignment = Alignment.Center
        ) {
            if (isCountingDown) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun GpsStatusPill(
    hasLocation: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        isLoading && !hasLocation -> IFLabColors.GpsSearching
        hasLocation -> IFLabColors.GpsLocked
        else -> IFLabColors.GpsError
    }
    val label = when {
        isLoading && !hasLocation -> "Searching"
        isLoading && hasLocation -> "Updating"
        hasLocation -> "GPS Locked"
        else -> "GPS Off"
    }

    val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gps_dot_alpha"
    )

    // 48dp tall touch container around the compact 36dp pill
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(IFLabColors.CameraChrome)
                .border(1.dp, IFLabColors.CameraChromeBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = dotColor.copy(alpha = if (isLoading) pulseAlpha else 1f),
                        shape = CircleShape
                    )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun CameraGridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shadowColor = Color.Black.copy(alpha = 0.25f)
        val lineColor = Color.White.copy(alpha = 0.36f)

        for (i in 1..2) {
            val x = w * i / 3f
            drawLine(shadowColor, Offset(x, 0f), Offset(x, h), strokeWidth = 2.5f)
            drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f)

            val y = h * i / 3f
            drawLine(shadowColor, Offset(0f, y), Offset(w, y), strokeWidth = 2.5f)
            drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
        }
    }
}

@Composable
private fun FocusReticle(
    center: Offset,
    triggerKey: Long
) {
    val scale = remember(triggerKey) { Animatable(1.38f) }
    val alpha = remember(triggerKey) { Animatable(1f) }

    LaunchedEffect(triggerKey) {
        scale.animateTo(1f, animationSpec = tween(durationMillis = 200))
        delay(550L)
        alpha.animateTo(0f, animationSpec = tween(durationMillis = 200))
    }

    val ringSizeDp = 64.dp
    val ringRadiusPx = with(LocalDensity.current) { (ringSizeDp / 2).toPx() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (center.x - ringRadiusPx).roundToInt(),
                    y = (center.y - ringRadiusPx).roundToInt()
                )
            }
            .size(ringSizeDp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            }
            .border(1.75.dp, IFLabColors.CameraAmber, CircleShape)
    )
}

@Composable
private fun GpsInfoSheetContent(
    location: LocationData?,
    address: GeocodedAddress?,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val statusColor = when {
        location != null -> IFLabColors.GpsLocked
        isLoading -> IFLabColors.GpsSearching
        else -> IFLabColors.GpsError
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Crisp status header (no nested icon-badge circle)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = when {
                        location != null -> "GPS Signal Locked"
                        isLoading -> "Acquiring GPS Signal…"
                        else -> "GPS Unavailable"
                    },
                    style = typography.titleMedium,
                    color = colors.onSurface
                )
            }
            Text(
                text = Formatters.formatAddressTitle(address),
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Inline reverse-geocoded street address (no card container)
        val detail = Formatters.formatAddressDetail(address)
        if (detail != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp)
                )
                Text(
                    text = detail,
                    style = typography.bodyMedium,
                    color = colors.onSurface
                )
            }
        }

        HorizontalDivider(color = colors.outlineVariant)

        // Flat 2-column tabular telemetry grid matching PhotoDetailsSheetContent
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            GpsTelemetryField(
                label = "Latitude",
                value = location?.let { String.format(Locale.US, "%.6f°", it.latitude) } ?: "—",
                modifier = Modifier.weight(1f)
            )
            GpsTelemetryField(
                label = "Longitude",
                value = location?.let { String.format(Locale.US, "%.6f°", it.longitude) } ?: "—",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            GpsTelemetryField(
                label = "Accuracy",
                value = Formatters.formatAccuracy(location?.accuracy),
                modifier = Modifier.weight(1f)
            )
            GpsTelemetryField(
                label = "Altitude",
                value = Formatters.formatAltitude(location?.altitude),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Unified neutral-dark actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    location?.let {
                        val coordText = String.format(Locale.US, "%.6f, %.6f", it.latitude, it.longitude)
                        clipboard.setText(AnnotatedString(coordText))
                        copied = true
                    }
                },
                enabled = location != null,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.onSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (copied) "Copied" else "Copy coords",
                    style = typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onRefresh,
                enabled = !isRefreshing,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = colors.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRefreshing) "Refreshing…" else "Refresh GPS",
                    style = typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GpsTelemetryField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        Text(
            text = value,
            style = IFLabTextStyles.MonoValue,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PermissionScreen(onGrantPermission: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.PhotoCamera,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Camera access required",
            style = typography.headlineSmall,
            color = colors.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "IFLab GPS Camera needs camera permission to capture geotagged field photos.",
            style = typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onGrantPermission,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "Allow camera access",
                style = typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}
