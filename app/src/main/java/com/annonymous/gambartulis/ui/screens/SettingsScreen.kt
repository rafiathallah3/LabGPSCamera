package com.annonymous.gambartulis.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.annonymous.gambartulis.BuildConfig
import com.annonymous.gambartulis.R
import com.annonymous.gambartulis.model.CameraSettings
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.model.LogoPosition
import com.annonymous.gambartulis.model.TimeFormat
import com.annonymous.gambartulis.ui.theme.IFLabColors
import com.annonymous.gambartulis.ui.theme.IFLabTextStyles
import com.annonymous.gambartulis.util.Formatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: CameraSettings,
    location: LocationData?,
    isRefreshingLocation: Boolean,
    onClose: () -> Unit,
    onToggleGrid: () -> Unit,
    onSelectTimeFormat: (TimeFormat) -> Unit,
    onSelectLogoPosition: (LogoPosition) -> Unit,
    onToggleMirrorImage: () -> Unit,
    onRefreshLocation: () -> Unit
) {
    BackHandler(onBack = onClose)

    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val gpsColor = if (location != null) IFLabColors.GpsLocked else IFLabColors.GpsSearching

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = typography.titleLarge,
                        color = colors.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to camera",
                            tint = colors.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    scrolledContainerColor = colors.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // Viewfinder preferences
            SettingsSectionLabel(title = "Viewfinder", topSpacing = 8.dp)

            SettingsSwitchRow(
                icon = Icons.Outlined.GridOn,
                title = "3×3 Grid Lines",
                subtitle = "Rule-of-thirds guides in the live preview",
                checked = settings.showGrid,
                onCheckedChange = { onToggleGrid() }
            )

            SettingsSwitchRow(
                icon = Icons.Outlined.Flip,
                title = "Mirror Image",
                subtitle = "Flip preview and captured photo horizontally",
                checked = settings.mirrorImage,
                onCheckedChange = { onToggleMirrorImage() }
            )

            SettingsSectionDivider()

            // Watermark & stamp preferences
            SettingsSectionLabel(title = "Watermark", topSpacing = 20.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Time Format",
                            style = typography.bodyLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Used on the GPS stamp and photo details",
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 38.dp)
                ) {
                    TimeFormat.entries.forEachIndexed { index, format ->
                        SegmentedButton(
                            selected = settings.timeFormat == format,
                            onClick = { onSelectTimeFormat(format) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TimeFormat.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = colors.surfaceContainerHighest,
                                activeContentColor = colors.onSurface,
                                activeBorderColor = colors.outline,
                                inactiveContainerColor = colors.surfaceContainerLow,
                                inactiveContentColor = colors.onSurfaceVariant,
                                inactiveBorderColor = colors.outlineVariant
                            )
                        ) {
                            Text(
                                text = format.label,
                                style = typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CropFree,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Logo Position",
                            style = typography.bodyLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Tap any corner inside the 3:4 frame",
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Text(
                        text = settings.logoPosition.label,
                        style = typography.labelMedium,
                        color = colors.onSurface
                    )
                }

                // Centered realistic 3:4 viewfinder miniature showing exact stamp & logo proportions
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LogoPositionViewfinderPicker(
                        selected = settings.logoPosition,
                        showGrid = settings.showGrid,
                        onSelect = onSelectLogoPosition
                    )
                }
            }

            SettingsSectionDivider()

            // Compact live GPS diagnostic row
            SettingsSectionLabel(title = "Location", topSpacing = 20.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 68.dp)
                    .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = null,
                    tint = gpsColor,
                    modifier = Modifier.size(22.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (location != null) "GPS Locked" else "Searching GPS…",
                            style = typography.bodyLarge,
                            color = colors.onSurface
                        )
                        if (location?.accuracy != null) {
                            Text(
                                text = Formatters.formatAccuracy(location.accuracy),
                                style = IFLabTextStyles.MonoCompact,
                                color = gpsColor
                            )
                        }
                    }

                    Text(
                        text = if (location != null) {
                            String.format(
                                Locale.US,
                                "%.5f°, %.5f°",
                                location.latitude,
                                location.longitude
                            )
                        } else {
                            "Waiting for satellite or network fix"
                        },
                        style = if (location != null) IFLabTextStyles.MonoCompact else typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onRefreshLocation,
                    enabled = !isRefreshingLocation
                ) {
                    if (isRefreshingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = colors.onSurface,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh GPS",
                            tint = colors.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "IFLab GPS Camera · v${BuildConfig.VERSION_NAME}",
                style = typography.bodySmall,
                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun SettingsSectionLabel(
    title: String,
    topSpacing: androidx.compose.ui.unit.Dp
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = 20.dp,
            end = 20.dp,
            top = topSpacing,
            bottom = 4.dp
        )
    )
}

@Composable
private fun SettingsSectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(top = 8.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = typography.bodyLarge,
                color = colors.onSurface
            )
            Text(
                text = subtitle,
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceContainerHighest,
                uncheckedBorderColor = colors.outline
            )
        )
    }
}

@Composable
private fun LogoPositionViewfinderPicker(
    selected: LogoPosition,
    showGrid: Boolean,
    onSelect: (LogoPosition) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val frameShape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .widthIn(max = 224.dp)
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(frameShape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outline, frameShape)
    ) {
        // Live reflection of the user's 3x3 grid preference inside the mini viewfinder
        if (showGrid) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridColor = Color.White.copy(alpha = 0.14f)
                for (i in 1..2) {
                    val x = size.width * i / 3f
                    val y = size.height * i / 3f
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Interactive 2x2 corner zone occupying the exact photo area above the GPS watermark bar
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ViewfinderCornerTarget(
                        position = LogoPosition.TOP_LEFT,
                        alignment = Alignment.TopStart,
                        isSelected = selected == LogoPosition.TOP_LEFT,
                        onClick = { onSelect(LogoPosition.TOP_LEFT) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                    ViewfinderCornerTarget(
                        position = LogoPosition.TOP_RIGHT,
                        alignment = Alignment.TopEnd,
                        isSelected = selected == LogoPosition.TOP_RIGHT,
                        onClick = { onSelect(LogoPosition.TOP_RIGHT) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ViewfinderCornerTarget(
                        position = LogoPosition.BOTTOM_LEFT,
                        alignment = Alignment.BottomStart,
                        isSelected = selected == LogoPosition.BOTTOM_LEFT,
                        onClick = { onSelect(LogoPosition.BOTTOM_LEFT) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                    ViewfinderCornerTarget(
                        position = LogoPosition.BOTTOM_RIGHT,
                        alignment = Alignment.BottomEnd,
                        isSelected = selected == LogoPosition.BOTTOM_RIGHT,
                        onClick = { onSelect(LogoPosition.BOTTOM_RIGHT) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                }
            }

            // Proportional GPS watermark bar so bottom corners visually sit right above it
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(IFLabColors.GpsError)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.65f))
                    )
                    Box(
                        modifier = Modifier
                            .width(106.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.32f))
                    )
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.24f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewfinderCornerTarget(
    position: LogoPosition,
    alignment: Alignment,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bracketColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        animationSpec = tween(durationMillis = 160),
        label = "corner_bracket"
    )

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Place logo at ${position.label}"
                selected = isSelected
            }
            .clickable(onClick = onClick)
            .padding(10.dp),
        contentAlignment = alignment
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.94f))
                    .border(1.5.dp, IFLabColors.CameraAmber, RoundedCornerShape(7.dp))
                    .padding(3.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_iflab),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Minimal viewfinder corner bracket reticle indicating a tappable snap corner
            Canvas(modifier = Modifier.size(22.dp)) {
                val stroke = 2.dp.toPx()
                val arm = 10.dp.toPx()
                val isLeft = position == LogoPosition.TOP_LEFT || position == LogoPosition.BOTTOM_LEFT
                val isTop = position == LogoPosition.TOP_LEFT || position == LogoPosition.TOP_RIGHT
                val cornerX = if (isLeft) stroke / 2f else size.width - stroke / 2f
                val cornerY = if (isTop) stroke / 2f else size.height - stroke / 2f
                val endX = if (isLeft) cornerX + arm else cornerX - arm
                val endY = if (isTop) cornerY + arm else cornerY - arm

                drawLine(
                    color = bracketColor,
                    start = Offset(cornerX, cornerY),
                    end = Offset(endX, cornerY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = bracketColor,
                    start = Offset(cornerX, cornerY),
                    end = Offset(cornerX, endY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
