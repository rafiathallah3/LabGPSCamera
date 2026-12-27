package com.annonymous.gambartulis.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.annonymous.gambartulis.model.GalleryPhoto
import com.annonymous.gambartulis.ui.theme.IFLabTextStyles
import com.annonymous.gambartulis.util.Formatters

private data class IndexedPhoto(
    val index: Int,
    val photo: GalleryPhoto
)

private data class GalleryDateGroup(
    val header: String,
    val items: List<IndexedPhoto>
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    photos: List<GalleryPhoto>,
    onClose: () -> Unit,
    onOpenPhoto: (Int) -> Unit,
    onShareSelected: (List<GalleryPhoto>) -> Unit,
    onDeleteSelected: (List<GalleryPhoto>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val haptic = LocalHapticFeedback.current

    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var photosPendingDelete by remember { mutableStateOf<List<GalleryPhoto>>(emptyList()) }

    // Keep selected IDs in sync if photos get deleted externally or after confirmation
    LaunchedEffect(photos) {
        val validIds = photos.map { it.id }.toSet()
        val pruned = selectedIds.intersect(validIds)
        if (pruned != selectedIds) {
            selectedIds = pruned
        }
        if (photos.isEmpty()) {
            isSelectionMode = false
        }
    }

    val exitSelection = {
        isSelectionMode = false
        selectedIds = emptySet()
    }

    BackHandler {
        if (isSelectionMode) {
            exitSelection()
        } else {
            onClose()
        }
    }

    val dateGroups = remember(photos) {
        val now = System.currentTimeMillis()
        val grouped = LinkedHashMap<String, MutableList<IndexedPhoto>>()
        photos.forEachIndexed { index, photo ->
            val label = Formatters.formatGalleryDateHeader(photo.timestampMillis, nowMillis = now)
            grouped.getOrPut(label) { mutableListOf() }.add(IndexedPhoto(index, photo))
        }
        grouped.entries.map { GalleryDateGroup(it.key, it.value) }
    }

    val selectedPhotos = remember(photos, selectedIds) {
        photos.filter { it.id in selectedIds }
    }
    val allSelected = photos.isNotEmpty() && selectedIds.size == photos.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Scaffold(
            containerColor = colors.background,
            topBar = {
                TopAppBar(
                    title = {
                        if (isSelectionMode) {
                            Text(
                                text = "${selectedIds.size} selected",
                                style = typography.titleLarge,
                                color = colors.onBackground
                            )
                        } else {
                            Column {
                                Text(
                                    text = "Gallery",
                                    style = typography.titleLarge,
                                    color = colors.onBackground
                                )
                                if (photos.isNotEmpty()) {
                                    val countLabel = if (photos.size == 1) "1 photo" else "${photos.size} photos"
                                    Text(
                                        text = countLabel,
                                        style = typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = if (isSelectionMode) exitSelection else onClose) {
                            Icon(
                                imageVector = if (isSelectionMode) {
                                    Icons.Filled.Close
                                } else {
                                    Icons.AutoMirrored.Filled.ArrowBack
                                },
                                contentDescription = if (isSelectionMode) "Cancel selection" else "Back",
                                tint = colors.onBackground
                            )
                        }
                    },
                    actions = {
                        if (isSelectionMode) {
                            TextButton(
                                onClick = {
                                    selectedIds = if (allSelected) {
                                        emptySet()
                                    } else {
                                        photos.map { it.id }.toSet()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SelectAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (allSelected) "Clear" else "All",
                                    style = typography.labelLarge
                                )
                            }
                        } else if (photos.isNotEmpty()) {
                            TextButton(onClick = { isSelectionMode = true }) {
                                Text(
                                    text = "Select",
                                    style = typography.labelLarge,
                                    color = colors.onSurface
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        scrolledContainerColor = colors.surfaceContainerLow
                    )
                )
            }
        ) { innerPadding ->
            if (photos.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No photos yet",
                        style = typography.titleMedium,
                        color = colors.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Captured GPS-stamped photos appear here grouped by date.",
                        style = typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        top = 4.dp,
                        bottom = if (isSelectionMode) 112.dp else 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    dateGroups.forEach { group ->
                        item(
                            key = "header_${group.header}",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.header,
                                    style = typography.titleSmall,
                                    color = colors.onBackground
                                )
                                Text(
                                    text = group.items.size.toString(),
                                    style = IFLabTextStyles.MonoCompact,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        items(
                            items = group.items,
                            key = { it.photo.id }
                        ) { indexed ->
                            val isSelected = indexed.photo.id in selectedIds
                            val inset by animateDpAsState(
                                targetValue = if (isSelected) 5.dp else 0.dp,
                                label = "tile_inset"
                            )

                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceContainerLow)
                                    .combinedClickable(
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedIds = if (isSelected) {
                                                    selectedIds - indexed.photo.id
                                                } else {
                                                    selectedIds + indexed.photo.id
                                                }
                                            } else {
                                                onOpenPhoto(indexed.index)
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isSelectionMode = true
                                            selectedIds = selectedIds + indexed.photo.id
                                        }
                                    )
                            ) {
                                AsyncImage(
                                    model = indexed.photo.uri,
                                    contentDescription = indexed.photo.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(inset)
                                        .clip(RoundedCornerShape(if (isSelected) 6.dp else 8.dp))
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 2.dp,
                                                    color = colors.primary,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                )

                                if (isSelectionMode) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) colors.primary
                                                else Color.Black.copy(alpha = 0.45f)
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isSelected) colors.primary else Color.White,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = colors.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Contextual Bottom Multi-Select Action Bar
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainer)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = colors.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (selectedPhotos.isNotEmpty()) {
                                onShareSelected(selectedPhotos)
                            }
                        },
                        enabled = selectedPhotos.isNotEmpty(),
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
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share (${selectedPhotos.size})",
                            style = typography.labelLarge
                        )
                    }

                    Button(
                        onClick = {
                            if (selectedPhotos.isNotEmpty()) {
                                photosPendingDelete = selectedPhotos.toList()
                            }
                        },
                        enabled = selectedPhotos.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = colors.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Delete (${selectedPhotos.size})",
                            style = typography.labelLarge
                        )
                    }
                }
            }
        }
        // Batch Delete Confirmation Dialog
        if (photosPendingDelete.isNotEmpty()) {
            val count = photosPendingDelete.size
            AlertDialog(
                onDismissRequest = { photosPendingDelete = emptyList() },
                containerColor = colors.surfaceContainer,
                titleContentColor = colors.onSurface,
                textContentColor = colors.onSurfaceVariant,
                title = {
                    Text(
                        text = if (count == 1) "Delete photo?" else "Delete $count photos?",
                        style = typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = if (count == 1) {
                            "\"${photosPendingDelete.first().displayName}\" will be permanently removed from your device."
                        } else {
                            "These $count photos will be permanently removed from your device."
                        },
                        style = typography.bodyMedium
                    )
                },
                dismissButton = {
                    TextButton(onClick = { photosPendingDelete = emptyList() }) {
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
                            val toDelete = photosPendingDelete
                            photosPendingDelete = emptyList()
                            exitSelection()
                            onDeleteSelected(toDelete)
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
