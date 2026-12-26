package com.annonymous.gambartulis.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.annonymous.gambartulis.model.CameraSettings
import com.annonymous.gambartulis.model.LogoPosition

@Composable
fun SettingsScreen(
    settings: CameraSettings,
    locationLocked: Boolean,
    onClose: () -> Unit,
    onToggleFlash: () -> Unit,
    onToggleFacing: () -> Unit,
    onToggleTimeFormat: () -> Unit,
    onSelectLogoPosition: (LogoPosition) -> Unit,
    onToggleMirrorImage: () -> Unit
) {
    BackHandler(onBack = onClose)

    var dropdownOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close Settings",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = "Settings",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.size(44.dp))
        }

        // Settings rows
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            SettingsRow(
                label = "Flash",
                value = settings.flash.label,
                onClick = onToggleFlash
            )

            SettingsRow(
                label = "Camera",
                value = settings.facing.label,
                onClick = onToggleFacing
            )

            SettingsRow(
                label = "GPS Status",
                value = if (locationLocked) "Locked" else "Searching...",
                valueColor = if (locationLocked) Color(0xFF4ADE80) else Color(0xFFF87171),
                onClick = null
            )

            SettingsRow(
                label = "Time Format",
                value = settings.timeFormat.label,
                onClick = onToggleTimeFormat
            )

            // Logo Position with expandable inline dropdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { dropdownOpen = !dropdownOpen }
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Logo Position",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = settings.logoPosition.label,
                        color = Color(0xFFA1A1AA),
                        fontSize = 16.sp
                    )
                    Icon(
                        imageVector = if (dropdownOpen) {
                            Icons.Filled.KeyboardArrowUp
                        } else {
                            Icons.Filled.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = Color(0xFFA1A1AA),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (dropdownOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    LogoPosition.entries.forEachIndexed { index, item ->
                        val isSelected = item == settings.logoPosition
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) Color(0xFF4ADE80).copy(alpha = 0.1f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onSelectLogoPosition(item)
                                    dropdownOpen = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.label,
                                color = if (isSelected) Color(0xFF4ADE80) else Color(0xFFD4D4D8),
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = Color(0xFF4ADE80),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (index < LogoPosition.entries.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                        }
                    }
                }
            } else {
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            }

            SettingsRow(
                label = "Mirror Image",
                value = if (settings.mirrorImage) "On" else "Off",
                valueColor = if (settings.mirrorImage) Color(0xFF4ADE80) else Color(0xFFA1A1AA),
                onClick = onToggleMirrorImage
            )
        }
    }
}

@Composable
private fun SettingsRow(
    label: String,
    value: String,
    valueColor: Color = Color(0xFFA1A1AA),
    onClick: (() -> Unit)?
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .let { mod -> if (onClick != null) mod.clickable(onClick = onClick) else mod }
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 16.sp
            )
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
    }
}
