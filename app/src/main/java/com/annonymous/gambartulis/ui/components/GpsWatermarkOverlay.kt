package com.annonymous.gambartulis.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.annonymous.gambartulis.R
import com.annonymous.gambartulis.model.DeviceOrientation
import com.annonymous.gambartulis.model.GeocodedAddress
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.model.LogoPosition
import com.annonymous.gambartulis.model.MapTileInfo
import com.annonymous.gambartulis.model.TimeFormat
import com.annonymous.gambartulis.util.Formatters

@Composable
fun GpsWatermarkOverlay(
    orientation: DeviceOrientation,
    logoPosition: LogoPosition,
    location: LocationData?,
    address: GeocodedAddress?,
    mapTileInfo: MapTileInfo?,
    mapTileBitmap: Bitmap?,
    timestampMillis: Long,
    timeFormat: TimeFormat,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val overlayWidth = if (orientation.isLandscape) maxHeight else maxWidth
        val overlayHeight = if (orientation.isLandscape) maxWidth else maxHeight

        // Wajib pakai requiredSize, kalau Modifier.size biasa kena clamp sama lebar portrait pas landscape 26/12/2026 21:30
        Column(
            modifier = Modifier
                .requiredSize(width = overlayWidth, height = overlayHeight)
                .graphicsLayer { rotationZ = orientation.overlayRotationDegrees }
        ) {
            // Top & middle area holds the IFLab logo so Bottom-Left / Bottom-Right always sit cleanly above the GPS card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val logoAlignment = when (logoPosition) {
                    LogoPosition.TOP_LEFT -> Alignment.TopStart
                    LogoPosition.TOP_RIGHT -> Alignment.TopEnd
                    LogoPosition.BOTTOM_LEFT -> Alignment.BottomStart
                    LogoPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                }
                val logoPadding = when (logoPosition) {
                    LogoPosition.TOP_LEFT -> Modifier.padding(top = 12.dp, start = 12.dp)
                    LogoPosition.TOP_RIGHT -> Modifier.padding(top = 12.dp, end = 12.dp)
                    LogoPosition.BOTTOM_LEFT -> Modifier.padding(start = 12.dp)
                    LogoPosition.BOTTOM_RIGHT -> Modifier.padding(end = 12.dp)
                }

                Box(
                    modifier = Modifier
                        .align(logoAlignment)
                        .then(logoPadding)
                        .background(
                            color = Color.White.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(9.dp)
                        )
                        .padding(4.5.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_iflab),
                        contentDescription = "IFLab Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(4.5.dp))
                    )
                }
            }

            // Bottom GPS Watermark Card (always at the physical bottom relative to how the phone is held)
            GpsWatermarkCard(
                location = location,
                address = address,
                mapTileInfo = mapTileInfo,
                mapTileBitmap = mapTileBitmap,
                timestampMillis = timestampMillis,
                timeFormat = timeFormat,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun GpsWatermarkCard(
    location: LocationData?,
    address: GeocodedAddress?,
    mapTileInfo: MapTileInfo?,
    mapTileBitmap: Bitmap?,
    timestampMillis: Long,
    timeFormat: TimeFormat,
    modifier: Modifier = Modifier
) {
    val addressTitle = Formatters.formatAddressTitle(address)
    val addressDetail = Formatters.formatAddressDetail(address)
    val coordsText = Formatters.formatCoordinates(location)
    val dateTimeText = Formatters.formatDateTime(timestampMillis, timeFormat)

    Box(
        modifier = modifier
            .background(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (mapTileInfo != null) {
                MapTileThumbnail(
                    tileInfo = mapTileInfo,
                    tileBitmap = mapTileBitmap
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = addressTitle,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.6f),
                            offset = Offset(1f, 1f),
                            blurRadius = 3f
                        )
                    )
                )

                if (addressDetail != null) {
                    Text(
                        text = addressDetail,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(0f, 1f),
                                blurRadius = 2f
                            )
                        )
                    )
                }

                Text(
                    text = coordsText,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )

                Text(
                    text = dateTimeText,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }
    }
}

@Composable
private fun MapTileThumbnail(
    tileInfo: MapTileInfo,
    tileBitmap: Bitmap?
) {
    BoxWithConstraints(
        modifier = Modifier
            .size(100.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1F2937))
            .border(
                width = 2.dp,
                color = Color.White.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp)
            )
    ) {
        if (tileBitmap != null && !tileBitmap.isRecycled) {
            Image(
                bitmap = tileBitmap.asImageBitmap(),
                contentDescription = "Satellite Map",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = tileInfo.url,
                contentDescription = "Satellite Map",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        val pinOffsetX = maxWidth * tileInfo.xFraction - 9.dp
        val pinOffsetY = maxHeight * tileInfo.yFraction - 18.dp

        Box(
            modifier = Modifier.offset(x = pinOffsetX, y = pinOffsetY),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(Color.White.copy(alpha = 0.7f), CircleShape)
            )
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "Current Location",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
