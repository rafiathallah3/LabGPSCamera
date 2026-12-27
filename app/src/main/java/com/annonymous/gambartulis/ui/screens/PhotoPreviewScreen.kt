package com.annonymous.gambartulis.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.annonymous.gambartulis.model.GalleryPhoto
import com.annonymous.gambartulis.model.PhotoMetadata
import com.annonymous.gambartulis.model.TimeFormat
import com.annonymous.gambartulis.ui.theme.IFLabColors
import com.annonymous.gambartulis.ui.theme.IFLabTextStyles
import com.annonymous.gambartulis.util.Formatters
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoPreviewScreen(
    photos: List<GalleryPhoto>,
    initialIndex: Int,
    fallbackUri: Uri?,
    timeFormat: TimeFormat,
    onClose: () -> Unit,
    onDelete: (GalleryPhoto) -> Unit,
    onShare: (Uri) -> Unit,
    onOpenGallery: () -> Unit,
    onLoadMetadata: suspend (GalleryPhoto) -> PhotoMetadata,
    onOpenInMaps: (Double, Double, String) -> Unit
) {
    BackHandler(onBack = onClose)

    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    val safeInitial = if (photos.isNotEmpty()) {
        initialIndex.coerceIn(0, photos.lastIndex)
    } else {
        0
    }

    val pagerState = rememberPagerState(
        initialPage = safeInitial,
        pageCount = { photos.size.coerceAtLeast(1) }
    )

    var isCurrentPageZoomed by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var photoPendingDelete by remember { mutableStateOf<GalleryPhoto?>(null) }
    var loadedMetadata by remember { mutableStateOf<PhotoMetadata?>(null) }
    var loadingMetadata by remember { mutableStateOf(false) }

    LaunchedEffect(initialIndex, photos.size) {
        if (photos.isNotEmpty()) {
            val target = initialIndex.coerceIn(0, photos.lastIndex)
            if (pagerState.currentPage != target) {
                pagerState.scrollToPage(target)
            }
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
    }

    val currentPhoto = photos.getOrNull(pagerState.currentPage)
    val currentUri = currentPhoto?.uri ?: fallbackUri
    val currentTimestamp = currentPhoto?.timestampMillis ?: System.currentTimeMillis()

    LaunchedEffect(showInfoSheet, currentPhoto?.id) {
        if (showInfoSheet && currentPhoto != null) {
            loadingMetadata = true
            loadedMetadata = onLoadMetadata(currentPhoto)
            loadingMetadata = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IFLabColors.CameraCanvas)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        if (photos.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val photo = photos[page]
                ZoomablePhotoPage(
                    uri = photo.uri,
                    contentDescription = photo.displayName,
                    isActivePage = pagerState.currentPage == page,
                    onZoomedChanged = { zoomed ->
                        if (pagerState.currentPage == page) {
                            isCurrentPageZoomed = zoomed
                        }
                    }
                )
            }
        } else if (fallbackUri != null) {
            ZoomablePhotoPage(
                uri = fallbackUri,
                contentDescription = "Photo Preview",
                isActivePage = true,
                onZoomedChanged = { isCurrentPageZoomed = it }
            )
        }

        // Top Header Overlay with subtle readability scrim and 48dp touch targets
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onClose) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(IFLabColors.CameraChrome.copy(alpha = 0.78f))
                            .border(1.dp, IFLabColors.CameraChromeBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = Formatters.formatDateTime(currentTimestamp, timeFormat),
                        style = typography.labelLarge.copy(
                            color = Color.White,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.7f),
                                offset = Offset(0f, 1f),
                                blurRadius = 4f
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (photos.size > 1) {
                        Text(
                            text = "${pagerState.currentPage + 1} of ${photos.size}",
                            style = IFLabTextStyles.MonoCompact,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                if (currentPhoto != null) {
                    IconButton(onClick = { showInfoSheet = true }) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(IFLabColors.CameraChrome.copy(alpha = 0.78f))
                                .border(1.dp, IFLabColors.CameraChromeBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Photo details",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Actions Overlay with subtle gradient scrim
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewActionButton(
                    icon = Icons.Outlined.Delete,
                    label = "Delete",
                    tint = colors.error,
                    enabled = currentPhoto != null,
                    onClick = { currentPhoto?.let { photoPendingDelete = it } }
                )
                PreviewActionButton(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    tint = Color.White,
                    enabled = currentUri != null,
                    onClick = { currentUri?.let(onShare) }
                )
                PreviewActionButton(
                    icon = Icons.Outlined.GridView,
                    label = "Gallery",
                    tint = Color.White,
                    enabled = true,
                    onClick = onOpenGallery
                )
            }
        }

        // Flat neutral-dark EXIF & GPS Photo Details Bottom Sheet
        if (showInfoSheet && currentPhoto != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showInfoSheet = false },
                sheetState = sheetState,
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurface
            ) {
                PhotoDetailsSheetContent(
                    metadata = loadedMetadata,
                    isLoading = loadingMetadata,
                    timeFormat = timeFormat,
                    onOpenInMaps = { lat, lng, label ->
                        showInfoSheet = false
                        onOpenInMaps(lat, lng, label)
                    }
                )
            }
        }
        // Delete Confirmation Dialog
        photoPendingDelete?.let { pending ->
            AlertDialog(
                onDismissRequest = { photoPendingDelete = null },
                containerColor = colors.surfaceContainer,
                titleContentColor = colors.onSurface,
                textContentColor = colors.onSurfaceVariant,
                title = {
                    Text(
                        text = "Delete photo?",
                        style = typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = "\"${pending.displayName}\" will be permanently removed from your device.",
                        style = typography.bodyMedium
                    )
                },
                dismissButton = {
                    TextButton(onClick = { photoPendingDelete = null }) {
                        Text(
                            text = "Cancel",
                            style = typography.labelLarge,
                            color = colors.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            photoPendingDelete = null
                            onDelete(pending)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = colors.onError
                        )
                    ) {
                        Text(
                            text = "Delete",
                            style = typography.labelLarge
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun ZoomablePhotoPage(
    uri: Uri,
    contentDescription: String,
    isActivePage: Boolean,
    onZoomedChanged: (Boolean) -> Unit
) {
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offset by remember(uri) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isActivePage) {
        if (!isActivePage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    LaunchedEffect(scale) {
        onZoomedChanged(scale > 1.02f)
    }

    fun clampOffset(raw: Offset, currentScale: Float): Offset {
        if (currentScale <= 1f || containerSize == IntSize.Zero) return Offset.Zero
        val maxX = (containerSize.width * (currentScale - 1f)) / 2f
        val maxY = (containerSize.height * (currentScale - 1f)) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IFLabColors.CameraCanvas)
            .onSizeChanged { containerSize = it }
            .pointerInput(uri) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            offset = Offset.Zero
                        }
                    }
                )
            }
            .pointerInput(uri) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                            scale = nextScale
                            offset = clampOffset(offset + panChange, nextScale)
                            event.changes.forEach { it.consume() }
                        } else if (pointerCount == 1 && scale > 1.02f) {
                            // Consume single-finger pan only when zoomed so HorizontalPager still swipes at 1x 27/12/2026 02:25
                            val panChange = event.calculatePan()
                            if (panChange != Offset.Zero) {
                                offset = clampOffset(offset + panChange, scale)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = uri,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

@Composable
private fun PhotoDetailsSheetContent(
    metadata: PhotoMetadata?,
    isLoading: Boolean,
    timeFormat: TimeFormat,
    onOpenInMaps: (Double, Double, String) -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isLoading || metadata == null) {
            // Subtle skeleton bars while EXIF loads (no centered spinner)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surfaceContainerHigh)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceContainerHigh.copy(alpha = 0.7f))
                )
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                repeat(2) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.surfaceContainerHigh.copy(alpha = 0.6f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.surfaceContainerHigh)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            return
        }

        // Crisp header: filename + capture timestamp
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = metadata.displayName,
                style = typography.titleMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = Formatters.formatDateTime(metadata.timestampMillis, timeFormat),
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        HorizontalDivider(color = colors.outlineVariant)

        // File specifications — flat 2-column tabular layout (zero nested cards)
        val resolution = if (metadata.width != null && metadata.height != null) {
            "${metadata.width} × ${metadata.height}"
        } else {
            "—"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SpecField(
                label = "Resolution",
                value = resolution,
                isMonospace = true,
                modifier = Modifier.weight(1f)
            )
            SpecField(
                label = "File size",
                value = Formatters.formatFileSize(metadata.fileSizeBytes),
                isMonospace = true,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = colors.outlineVariant)

        // GPS EXIF telemetry section
        val lat = metadata.latitude
        val lng = metadata.longitude
        if (lat != null && lng != null) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(IFLabColors.GpsLocked)
                    )
                    Text(
                        text = "GPS EXIF",
                        style = typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    SpecField(
                        label = "Latitude",
                        value = String.format(Locale.US, "%.6f°", lat),
                        isMonospace = true,
                        modifier = Modifier.weight(1f)
                    )
                    SpecField(
                        label = "Longitude",
                        value = String.format(Locale.US, "%.6f°", lng),
                        isMonospace = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (metadata.altitude != null || !metadata.software.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        if (metadata.altitude != null) {
                            SpecField(
                                label = "Altitude",
                                value = Formatters.formatAltitude(metadata.altitude),
                                isMonospace = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (!metadata.software.isNullOrBlank()) {
                            SpecField(
                                label = "Captured with",
                                value = metadata.software,
                                isMonospace = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Cohesive neutral-dark action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val coordText = String.format(Locale.US, "%.6f, %.6f", lat, lng)
                        clipboard.setText(AnnotatedString(coordText))
                        copied = true
                    },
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
                    onClick = { onOpenInMaps(lat, lng, metadata.displayName) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Map,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open in Maps",
                        style = typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOff,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "No GPS coordinates embedded in this photo.",
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SpecField(
    label: String,
    value: String,
    isMonospace: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (isMonospace) IFLabTextStyles.MonoValue else typography.bodyLarge,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PreviewActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(min = 84.dp)
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(IFLabColors.CameraChrome.copy(alpha = 0.86f))
            .border(1.dp, IFLabColors.CameraChromeBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) tint else tint.copy(alpha = 0.38f)
        )
    }
}
