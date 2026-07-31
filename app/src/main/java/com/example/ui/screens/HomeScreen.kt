package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaItem
import com.example.data.model.SortOption
import com.example.ui.components.CreateAlbumDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.ImportProgressDialog
import com.example.ui.components.MediaGridItem
import com.example.ui.components.StorageIndicatorCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.DarkBorderGlass
import com.example.ui.theme.DarkBorderGlassSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FrostedPrimaryGradient
import com.example.ui.theme.PrimaryBlue
import com.example.ui.viewmodel.VaultViewModel

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.SelectionBottomBar
import com.example.ui.components.SelectionTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: VaultViewModel,
    onNavigateToMediaViewer: (Long) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToRecycleBin: () -> Unit,
    onNavigateToHidden: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val photoCount by viewModel.photoCount.collectAsState()
    val videoCount by viewModel.videoCount.collectAsState()
    val albumCount by viewModel.albumCount.collectAsState()
    val totalStorageUsed by viewModel.totalStorageUsed.collectAsState()
    val visibleMedia by viewModel.visibleMedia.collectAsState()
    val importProgress by viewModel.importProgress.collectAsState()
    val currentSort by viewModel.sortOption.collectAsState()
    val selectedMediaIds by viewModel.selectedMediaIds.collectAsState()
    val isSelectionMode = selectedMediaIds.isNotEmpty()

    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var batchExportResult by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isBatchExporting by remember { mutableStateOf(false) }

    // Multi Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMediaFiles(uris)
        }
    }

    // Video / Generic File Picker
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMediaFiles(uris)
        }
    }

    if (importProgress.isImporting) {
        ImportProgressDialog(current = importProgress.current, total = importProgress.total)
    }

    if (batchExportResult != null) {
        AlertDialog(
            onDismissRequest = { batchExportResult = null },
            title = {
                Text(
                    text = batchExportResult!!.first,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = batchExportResult!!.second,
                    color = Color(0xFFCBD5E1)
                )
            },
            confirmButton = {
                TextButton(onClick = { batchExportResult = null }) {
                    Text("OK", fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
            },
            containerColor = Color(0xFF1E293B)
        )
    }

    if (showCreateAlbumDialog) {
        CreateAlbumDialog(
            onDismiss = { showCreateAlbumDialog = false },
            onConfirm = { name ->
                viewModel.createAlbum(name)
                showCreateAlbumDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                SelectionTopAppBar(
                    selectedCount = selectedMediaIds.size,
                    totalCount = visibleMedia.size,
                    onClearSelection = { viewModel.clearMediaSelection() },
                    onSelectAllToggle = {
                        if (selectedMediaIds.size == visibleMedia.size) {
                            viewModel.clearMediaSelection()
                        } else {
                            viewModel.selectAllMedia(visibleMedia.map { it.id })
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(brush = FrostedPrimaryGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Vault",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onNavigateToSearch,
                            modifier = Modifier
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Color(0x1AFFFFFF))
                        ) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Color.White)
                        }
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Color(0x1AFFFFFF))
                        ) {
                            Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF0A0C10)
                    )
                )
            }
        },
        bottomBar = {
            if (isSelectionMode) {
                SelectionBottomBar(
                    selectedCount = selectedMediaIds.size,
                    isProcessing = isBatchExporting,
                    onFavorite = {
                        val selectedItems = visibleMedia.filter { selectedMediaIds.contains(it.id) }
                        val anyNotFav = selectedItems.any { !it.isFavorite }
                        viewModel.batchToggleFavorite(selectedMediaIds, anyNotFav)
                    },
                    onExportToGallery = {
                        val selectedItems = visibleMedia.filter { selectedMediaIds.contains(it.id) }
                        if (selectedItems.isNotEmpty()) {
                            isBatchExporting = true
                            viewModel.batchExportToGallery(
                                selectedItems,
                                onProgress = { _, _ -> },
                                onResult = { success, total ->
                                    isBatchExporting = false
                                    batchExportResult = Pair(
                                        "Saved to Gallery",
                                        "$success out of $total items have been successfully saved to your phone gallery (Pictures/MXPrivateGallery)."
                                    )
                                }
                            )
                        }
                    },
                    onShare = {
                        val selectedItems = visibleMedia.filter { selectedMediaIds.contains(it.id) }
                        if (selectedItems.isNotEmpty()) {
                            viewModel.isSharingIntent = true
                            viewModel.shareMultipleMedia(context, coroutineScope, selectedItems) {
                                viewModel.clearMediaSelection()
                            }
                        }
                    },
                    onDelete = {
                        viewModel.batchMoveToTrash(selectedMediaIds)
                    }
                )
            }
        },
        floatingActionButton = {
            if (!isSelectionMode) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(brush = FrostedPrimaryGradient)
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Import Media",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Storage Stats Card Header
            item(span = { GridItemSpan(3) }) {
                StorageIndicatorCard(
                    photoCount = photoCount,
                    videoCount = videoCount,
                    albumCount = albumCount,
                    totalBytesUsed = totalStorageUsed
                )
            }

            // Quick Action Buttons Grid
            item(span = { GridItemSpan(3) }) {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionCard(
                            title = "Import Photos",
                            icon = Icons.Default.AddPhotoAlternate,
                            color = PrimaryBlue,
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ActionCard(
                            title = "Import Videos",
                            icon = Icons.Default.VideoCall,
                            color = AccentPurple,
                            onClick = { videoPickerLauncher.launch("video/*") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionCard(
                            title = "Favorites",
                            icon = Icons.Default.Favorite,
                            color = ErrorRed,
                            onClick = onNavigateToFavorites,
                            modifier = Modifier.weight(1f)
                        )
                        ActionCard(
                            title = "Recycle Bin",
                            icon = Icons.Default.DeleteSweep,
                            color = AccentCyan,
                            onClick = onNavigateToRecycleBin,
                            modifier = Modifier.weight(1f)
                        )
                        ActionCard(
                            title = "Create Album",
                            icon = Icons.Default.Add,
                            color = PrimaryBlue,
                            onClick = { showCreateAlbumDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Recent Section Header & Sort Option
            item(span = { GridItemSpan(3) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Vault Items (${visibleMedia.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(imageVector = Icons.Default.Sort, contentDescription = "Sort")
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            SortOption.values().forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        viewModel.setSortOption(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Media Grid or Empty State
            if (visibleMedia.isEmpty()) {
                item(span = { GridItemSpan(3) }) {
                    EmptyStateView(
                        title = "Your Private Vault is Empty",
                        description = "Tap 'Import Photos' or 'Import Videos' to hide and encrypt your private memories safely.",
                        icon = Icons.Default.Security
                    )
                }
            } else {
                items(visibleMedia, key = { it.id }) { item ->
                    MediaGridItem(
                        item = item,
                        isSelectionMode = isSelectionMode,
                        isSelected = selectedMediaIds.contains(item.id),
                        onClick = {
                            if (isSelectionMode) {
                                viewModel.toggleMediaSelection(item.id)
                            } else {
                                onNavigateToMediaViewer(item.id)
                            }
                        },
                        onLongClick = {
                            viewModel.toggleMediaSelection(item.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionCard(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        backgroundColor = Color(0x14FFFFFF),
        borderColor = DarkBorderGlassSubtle,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = Color.White
            )
        }
    }
}
