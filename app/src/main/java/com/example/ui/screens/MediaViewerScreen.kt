package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Delete
import android.widget.Toast
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.security.EncryptionManager
import com.example.ui.components.MediaDetailsDialog
import com.example.ui.components.RenameDialog
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaViewerScreen(
    mediaId: Long,
    viewModel: VaultViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val visibleMedia by viewModel.visibleMedia.collectAsState()
    val mediaItem = remember(visibleMedia, mediaId) { visibleMedia.find { it.id == mediaId } }

    val albums by viewModel.albums.collectAsState()

    var showDetailsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showMoveMenu by remember { mutableStateOf(false) }
    var exportResultDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }

    var isNavigatingBack by remember { mutableStateOf(false) }

    fun safeNavigateBack() {
        if (!isNavigatingBack) {
            isNavigatingBack = true
            onNavigateBack()
        }
    }

    LaunchedEffect(mediaItem) {
        if (mediaItem == null && !isNavigatingBack) {
            safeNavigateBack()
        }
    }

    if (mediaItem == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        )
        return
    }

    if (exportResultDialog != null) {
        AlertDialog(
            onDismissRequest = { exportResultDialog = null },
            title = {
                Text(
                    text = exportResultDialog!!.first,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = exportResultDialog!!.second,
                    color = Color(0xFFCBD5E1)
                )
            },
            confirmButton = {
                TextButton(onClick = { exportResultDialog = null }) {
                    Text("OK", fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
            },
            containerColor = Color(0xFF1E293B)
        )
    }

    if (showDetailsDialog) {
        MediaDetailsDialog(item = mediaItem, onDismiss = { showDetailsDialog = false })
    }

    if (showRenameDialog) {
        RenameDialog(
            initialName = mediaItem.fileName,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.renameMedia(mediaItem.id, newName)
                showRenameDialog = false
            }
        )
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = mediaItem.fileName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { safeNavigateBack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        enabled = !isExporting,
                        onClick = {
                            isExporting = true
                            viewModel.exportToPublicGallery(mediaItem) { success ->
                                isExporting = false
                                if (success) {
                                    val typeName = if (mediaItem.mediaType == MediaType.VIDEO) "Video" else "Photo"
                                    exportResultDialog = Pair(
                                        "$typeName Saved to Gallery",
                                        "The $typeName has been successfully saved to your phone gallery (Pictures/MXPrivateGallery)."
                                    )
                                } else {
                                    exportResultDialog = Pair(
                                        "Export Failed",
                                        "Could not save the media item to public gallery. Please try again."
                                    )
                                }
                            }
                        }
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(imageVector = Icons.Default.Download, contentDescription = "Save to Public Gallery", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { showDetailsDialog = true }) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = "Details", tint = Color.White)
                    }
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Rename", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.5f))
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.8f))
                    .navigationBarsPadding()
                    .padding(vertical = 12.dp, horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Favorite
                IconButton(onClick = { viewModel.toggleFavorite(mediaItem.id, !mediaItem.isFavorite) }) {
                    Icon(
                        imageVector = if (mediaItem.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (mediaItem.isFavorite) ErrorRed else Color.White
                    )
                }

                // Move to Album
                Box {
                    IconButton(onClick = { showMoveMenu = true }) {
                        Icon(imageVector = Icons.Default.DriveFileMove, contentDescription = "Move to Album", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showMoveMenu,
                        onDismissRequest = { showMoveMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Unassigned)") },
                            onClick = {
                                viewModel.moveMediaToAlbum(mediaItem.id, null)
                                showMoveMenu = false
                            }
                        )
                        albums.forEach { album ->
                            DropdownMenuItem(
                                text = { Text(album.name) },
                                onClick = {
                                    viewModel.moveMediaToAlbum(mediaItem.id, album.id)
                                    showMoveMenu = false
                                }
                            )
                        }
                    }
                }

                // Share
                IconButton(
                    enabled = !isSharing,
                    onClick = {
                        isSharing = true
                        viewModel.isSharingIntent = true
                        shareMediaFile(context, coroutineScope, mediaItem) {
                            isSharing = false
                        }
                    }
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                    }
                }

                // Delete to Trash
                IconButton(onClick = {
                    viewModel.moveToTrash(mediaItem.id)
                    safeNavigateBack()
                }) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = ErrorRed)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            if (mediaItem.mediaType == MediaType.PHOTO) {
                ZoomableImageView(item = mediaItem)
            } else {
                VideoPlayerView(item = mediaItem)
            }
        }
    }
}

@Composable
private fun ZoomableImageView(item: MediaItem) {
    val context = LocalContext.current
    var bitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(item.id) { mutableStateOf(true) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(item.id) {
        withContext(Dispatchers.IO) {
            try {
                val tempFile = EncryptionManager.getDecryptedTempFile(context, item.encryptedFilePath, item.mimeType)
                if (tempFile != null && tempFile.exists()) {
                    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(tempFile.absolutePath, boundsOptions)

                    var sampleSize = 1
                    val maxDimension = 2048
                    while (boundsOptions.outWidth / sampleSize > maxDimension || boundsOptions.outHeight / sampleSize > maxDimension) {
                        sampleSize *= 2
                    }

                    val decodeOptions = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    bitmap = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOptions)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    if (isLoading) {
        CircularProgressIndicator(color = PrimaryBlue)
    } else if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = item.fileName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        if (scale > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                )
        )
    }
}

@Composable
private fun VideoPlayerView(item: MediaItem) {
    val context = LocalContext.current
    var tempVideoFile by remember(item.id) { mutableStateOf<File?>(null) }
    var isLoading by remember(item.id) { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        withContext(Dispatchers.IO) {
            val file = EncryptionManager.getDecryptedTempFile(context, item.encryptedFilePath, item.mimeType)
            tempVideoFile = file
            isLoading = false
        }
    }

    if (isLoading || tempVideoFile == null) {
        CircularProgressIndicator(color = PrimaryBlue)
    } else {
        val exoPlayer = remember(tempVideoFile) {
            ExoPlayer.Builder(context).build().apply {
                val mediaItem = ExoMediaItem.fromUri(Uri.fromFile(tempVideoFile))
                setMediaItem(mediaItem)
                prepare()
                playWhenReady = true
            }
        }

        DisposableEffect(exoPlayer) {
            onDispose {
                exoPlayer.release()
            }
        }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun shareMediaFile(
    context: Context,
    scope: CoroutineScope,
    item: MediaItem,
    onDone: () -> Unit
) {
    scope.launch(Dispatchers.IO) {
        try {
            val tempFile = EncryptionManager.getDecryptedTempFile(context, item.encryptedFilePath, item.mimeType)
            if (tempFile != null && tempFile.exists()) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    tempFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = item.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Media")
                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            withContext(Dispatchers.Main) {
                onDone()
            }
        }
    }
}
