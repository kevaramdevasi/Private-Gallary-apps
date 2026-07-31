package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.local.AlbumDao
import com.example.data.local.MediaItemDao
import com.example.data.local.PreferencesManager
import com.example.data.model.Album
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.security.EncryptionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.util.UUID

class VaultRepository(
    private val context: Context,
    private val mediaItemDao: MediaItemDao,
    private val albumDao: AlbumDao,
    val preferencesManager: PreferencesManager
) {
    private val vaultMediaDir: File by lazy {
        File(context.filesDir, "vault_media").apply { mkdirs() }
    }

    private val vaultThumbnailsDir: File by lazy {
        File(context.filesDir, "vault_thumbnails").apply { mkdirs() }
    }

    val visibleMedia: Flow<List<MediaItem>> = mediaItemDao.getAllVisibleMedia()
    val photos: Flow<List<MediaItem>> = mediaItemDao.getMediaByType(MediaType.PHOTO)
    val videos: Flow<List<MediaItem>> = mediaItemDao.getMediaByType(MediaType.VIDEO)
    val favoriteMedia: Flow<List<MediaItem>> = mediaItemDao.getFavoriteMedia()
    val hiddenMedia: Flow<List<MediaItem>> = mediaItemDao.getHiddenMedia()
    val recycledMedia: Flow<List<MediaItem>> = mediaItemDao.getRecycledMedia()
    val albums: Flow<List<Album>> = albumDao.getAllAlbums()
    val photoCount: Flow<Int> = mediaItemDao.getPhotoCount()
    val videoCount: Flow<Int> = mediaItemDao.getVideoCount()
    val albumCount: Flow<Int> = albumDao.getAlbumCount()
    val totalStorageUsed: Flow<Long?> = mediaItemDao.getTotalStorageUsed()

    fun getMediaByAlbum(albumId: Long): Flow<List<MediaItem>> = mediaItemDao.getMediaByAlbum(albumId)
    fun searchMedia(query: String): Flow<List<MediaItem>> = mediaItemDao.searchMedia(query)

    suspend fun importMedia(
        uris: List<Uri>,
        albumId: Long? = null,
        onProgress: (current: Int, total: Int) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        var importedCount = 0
        val total = uris.size

        uris.forEachIndexed { index, uri ->
            try {
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                val isVideo = mimeType.contains("video", ignoreCase = true)
                val mediaType = if (isVideo) MediaType.VIDEO else MediaType.PHOTO

                val originalName = getFileNameFromUri(uri) ?: "media_${System.currentTimeMillis()}"
                val uuid = UUID.randomUUID().toString()
                val encryptedFile = File(vaultMediaDir, "$uuid.enc")

                // Encrypt and copy file into private storage
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    EncryptionManager.encryptStream(inputStream, encryptedFile)
                }

                var fileSize = encryptedFile.length()
                var durationMs = 0L
                var width = 0
                var height = 0
                var thumbPath: String? = null

                if (isVideo) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        durationMs = durationStr?.toLongOrNull() ?: 0L
                        val wStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                        width = wStr?.toIntOrNull() ?: 0
                        val hStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                        height = hStr?.toIntOrNull() ?: 0

                        // Extract frame for thumbnail
                        val bitmap = retriever.getFrameAtTime(1000000) // 1 second
                        if (bitmap != null) {
                            val thumbFile = File(vaultThumbnailsDir, "thumb_$uuid.jpg")
                            saveBitmapEncrypted(bitmap, thumbFile)
                            thumbPath = thumbFile.absolutePath
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        retriever.release()
                    }
                } else {
                    // Photo dimensions & thumbnail
                    try {
                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, options)
                        }
                        width = options.outWidth
                        height = options.outHeight

                        // Save thumbnail bitmap
                        val thumbBitmap = createPhotoThumbnail(uri)
                        if (thumbBitmap != null) {
                            val thumbFile = File(vaultThumbnailsDir, "thumb_$uuid.jpg")
                            saveBitmapEncrypted(thumbBitmap, thumbFile)
                            thumbPath = thumbFile.absolutePath
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val item = MediaItem(
                    fileName = originalName,
                    originalName = originalName,
                    mimeType = mimeType,
                    mediaType = mediaType,
                    encryptedFilePath = encryptedFile.absolutePath,
                    thumbnailPath = thumbPath,
                    fileSize = fileSize,
                    durationMs = durationMs,
                    width = width,
                    height = height,
                    createdAt = System.currentTimeMillis(),
                    albumId = albumId
                )

                mediaItemDao.insertMedia(item)
                importedCount++
            } catch (e: Exception) {
                e.printStackTrace()
            }
            onProgress(index + 1, total)
        }
        importedCount
    }

    private fun createPhotoThumbnail(uri: Uri): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inSampleSize = 8 }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun saveBitmapEncrypted(bitmap: Bitmap, outputFile: File) {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos)
        val bais = ByteArrayInputStream(baos.toByteArray())
        EncryptionManager.encryptStream(bais, outputFile)
    }

    suspend fun exportToPublicGallery(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        try {
            val encryptedFile = File(item.encryptedFilePath)
            if (!encryptedFile.exists()) return@withContext false

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, item.fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val subFolder = if (item.mediaType == MediaType.VIDEO) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "$subFolder/MXPrivateGallery")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val externalUri = if (item.mediaType == MediaType.VIDEO) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            val uri = context.contentResolver.insert(externalUri, contentValues)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    EncryptionManager.decryptStream(encryptedFile, outputStream)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(uri, contentValues, null, null)
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun exportMultipleToPublicGallery(
        items: List<MediaItem>,
        onProgress: (Int, Int) -> Unit
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val total = items.size
        var completedCount = 0
        val deferredList = items.map { item ->
            async {
                val success = exportToPublicGallery(item)
                val current: Int
                synchronized(this@withContext) {
                    completedCount++
                    current = completedCount
                }
                onProgress(current, total)
                success
            }
        }
        val results = deferredList.awaitAll()
        val successCount = results.count { it }
        Pair(successCount, total)
    }

    private fun getFileNameFromUri(uri: Uri): String? {
        var name: String? = null
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    name = it.getString(index)
                }
            }
        }
        return name ?: uri.lastPathSegment
    }

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        mediaItemDao.setFavorite(id, isFavorite)
    }

    suspend fun toggleHide(id: Long, isHidden: Boolean) {
        mediaItemDao.setHidden(id, isHidden)
    }

    suspend fun moveToTrash(id: Long) {
        mediaItemDao.moveToTrash(id)
    }

    suspend fun restoreFromTrash(id: Long) {
        mediaItemDao.restoreFromTrash(id)
    }

    suspend fun deletePermanently(item: MediaItem) = withContext(Dispatchers.IO) {
        try {
            val encFile = File(item.encryptedFilePath)
            if (encFile.exists()) encFile.delete()

            item.thumbnailPath?.let {
                val thumbFile = File(it)
                if (thumbFile.exists()) thumbFile.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaItemDao.deletePermanently(item.id)
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        // Collect deleted items to delete physical files
        mediaItemDao.getRecycledMedia().collect { items ->
            items.forEach { item ->
                File(item.encryptedFilePath).delete()
                item.thumbnailPath?.let { File(it).delete() }
            }
            mediaItemDao.emptyTrash()
        }
    }

    suspend fun createAlbum(name: String, coverPath: String? = null): Long {
        val album = Album(name = name, coverPath = coverPath)
        return albumDao.insertAlbum(album)
    }

    suspend fun updateAlbum(album: Album) {
        albumDao.updateAlbum(album)
    }

    suspend fun deleteAlbum(id: Long) {
        albumDao.unassignAlbumMedia(id)
        albumDao.deleteAlbum(id)
    }

    suspend fun moveMediaToAlbum(mediaId: Long, albumId: Long?) {
        val item = mediaItemDao.getMediaById(mediaId)
        item?.let {
            mediaItemDao.updateMedia(it.copy(albumId = albumId))
        }
    }

    suspend fun renameMedia(id: Long, newName: String) {
        val item = mediaItemDao.getMediaById(id)
        item?.let {
            mediaItemDao.updateMedia(it.copy(fileName = newName))
        }
    }
}
