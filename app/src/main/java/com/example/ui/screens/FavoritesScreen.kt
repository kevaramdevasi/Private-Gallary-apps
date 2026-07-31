package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediaGridItem
import com.example.ui.viewmodel.VaultViewModel

import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.SelectionBottomBar
import com.example.ui.components.SelectionTopAppBar
import com.example.ui.theme.PrimaryBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: VaultViewModel,
    onNavigateToMediaViewer: (Long) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val favorites by viewModel.favorites.collectAsState()
    val selectedMediaIds by viewModel.selectedMediaIds.collectAsState()
    val isSelectionMode = selectedMediaIds.isNotEmpty()

    var batchExportResult by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isBatchExporting by remember { mutableStateOf(false) }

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

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                SelectionTopAppBar(
                    selectedCount = selectedMediaIds.size,
                    totalCount = favorites.size,
                    onClearSelection = { viewModel.clearMediaSelection() },
                    onSelectAllToggle = {
                        if (selectedMediaIds.size == favorites.size) {
                            viewModel.clearMediaSelection()
                        } else {
                            viewModel.selectAllMedia(favorites.map { it.id })
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = { Text("Favorite Media", fontWeight = FontWeight.Bold, color = Color.White) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0C10))
                )
            }
        },
        bottomBar = {
            if (isSelectionMode) {
                SelectionBottomBar(
                    selectedCount = selectedMediaIds.size,
                    isProcessing = isBatchExporting,
                    onFavorite = {
                        val selectedItems = favorites.filter { selectedMediaIds.contains(it.id) }
                        val anyNotFav = selectedItems.any { !it.isFavorite }
                        viewModel.batchToggleFavorite(selectedMediaIds, anyNotFav)
                    },
                    onExportToGallery = {
                        val selectedItems = favorites.filter { selectedMediaIds.contains(it.id) }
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
                        val selectedItems = favorites.filter { selectedMediaIds.contains(it.id) }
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
        }
    ) { innerPadding ->
        if (favorites.isEmpty()) {
            EmptyStateView(
                title = "No Favorites Yet",
                description = "Tap the heart icon on any photo or video to add it to your favorites.",
                icon = Icons.Default.FavoriteBorder,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(favorites, key = { it.id }) { item ->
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
