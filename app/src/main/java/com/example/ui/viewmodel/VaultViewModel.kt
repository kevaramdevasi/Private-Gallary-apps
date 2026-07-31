package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.local.VaultDatabase
import com.example.data.model.Album
import com.example.data.model.LockType
import com.example.data.model.MediaItem
import com.example.data.model.SecuritySettings
import com.example.data.model.SortOption
import com.example.data.repository.VaultRepository
import com.example.security.SecurityLockManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.security.EncryptionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImportProgressState(
    val isImporting: Boolean = false,
    val current: Int = 0,
    val total: Int = 0
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val database = VaultDatabase.getDatabase(application)
    private val preferencesManager = PreferencesManager(application)
    val repository = VaultRepository(
        context = application,
        mediaItemDao = database.mediaItemDao(),
        albumDao = database.albumDao(),
        preferencesManager = preferencesManager
    )

    val securitySettings: StateFlow<SecuritySettings> = preferencesManager.securitySettings

    var isSharingIntent: Boolean = false

    private val _selectedMediaIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedMediaIds: StateFlow<Set<Long>> = _selectedMediaIds.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _importProgress = MutableStateFlow(ImportProgressState())
    val importProgress: StateFlow<ImportProgressState> = _importProgress.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.NEWEST)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    // Media Flows sorted and filtered
    val visibleMedia: StateFlow<List<MediaItem>> = combine(
        repository.visibleMedia,
        _searchQuery,
        _sortOption
    ) { items, query, sort ->
        var list = if (query.isBlank()) items else items.filter {
            it.fileName.contains(query, ignoreCase = true) || it.originalName.contains(query, ignoreCase = true)
        }
        list = when (sort) {
            SortOption.NEWEST -> list.sortedByDescending { it.createdAt }
            SortOption.OLDEST -> list.sortedBy { it.createdAt }
            SortOption.NAME -> list.sortedBy { it.fileName.lowercase() }
            SortOption.SIZE -> list.sortedByDescending { it.fileSize }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val photos: StateFlow<List<MediaItem>> = repository.photos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val videos: StateFlow<List<MediaItem>> = repository.videos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favorites: StateFlow<List<MediaItem>> = repository.favoriteMedia.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recycledMedia: StateFlow<List<MediaItem>> = repository.recycledMedia.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val albums: StateFlow<List<Album>> = repository.albums.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val photoCount: StateFlow<Int> = repository.photoCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val videoCount: StateFlow<Int> = repository.videoCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val albumCount: StateFlow<Int> = repository.albumCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val totalStorageUsed: StateFlow<Long> = repository.totalStorageUsed.combine(MutableStateFlow(0L)) { used, _ -> used ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    fun unlockApp() {
        _isAppUnlocked.value = true
        SecurityLockManager.resetFailedAttempts()
    }

    fun lockApp() {
        if (securitySettings.value.lockType != LockType.NONE) {
            _isAppUnlocked.value = false
        }
    }

    fun completeOnboarding() {
        preferencesManager.setOnboardingCompleted(true)
    }

    fun setupSecurityLock(lockType: LockType, secret: String, biometricEnabled: Boolean = false) {
        val salt = SecurityLockManager.generateSalt()
        val hash = SecurityLockManager.hashSecret(secret, salt)
        preferencesManager.saveSecurityLock(
            lockType = lockType,
            secretHash = hash,
            salt = salt,
            biometricEnabled = biometricEnabled
        )
        unlockApp()
    }

    fun verifySecret(secret: String): Boolean {
        if (SecurityLockManager.isLockedOut()) return false
        val settings = securitySettings.value
        val inputHash = SecurityLockManager.hashSecret(secret, settings.salt)
        val isCorrect = inputHash == settings.secretHash
        if (isCorrect) {
            unlockApp()
        } else {
            SecurityLockManager.recordFailedAttempt()
        }
        return isCorrect
    }

    fun importMediaFiles(uris: List<Uri>, albumId: Long? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _importProgress.value = ImportProgressState(isImporting = true, current = 0, total = uris.size)
            repository.importMedia(uris, albumId) { current, total ->
                _importProgress.value = ImportProgressState(isImporting = true, current = current, total = total)
            }
            _importProgress.value = ImportProgressState(isImporting = false)
        }
    }

    fun toggleFavorite(id: Long, isFavorite: Boolean) {
        viewModelScope.launch { repository.toggleFavorite(id, isFavorite) }
    }

    fun toggleHide(id: Long, isHidden: Boolean) {
        viewModelScope.launch { repository.toggleHide(id, isHidden) }
    }

    fun moveToTrash(id: Long) {
        viewModelScope.launch { repository.moveToTrash(id) }
    }

    fun restoreFromTrash(id: Long) {
        viewModelScope.launch { repository.restoreFromTrash(id) }
    }

    fun deletePermanently(item: MediaItem) {
        viewModelScope.launch { repository.deletePermanently(item) }
    }

    fun emptyTrash() {
        viewModelScope.launch { repository.emptyTrash() }
    }

    fun createAlbum(name: String) {
        viewModelScope.launch { repository.createAlbum(name) }
    }

    fun deleteAlbum(id: Long) {
        viewModelScope.launch { repository.deleteAlbum(id) }
    }

    fun moveMediaToAlbum(mediaId: Long, albumId: Long?) {
        viewModelScope.launch { repository.moveMediaToAlbum(mediaId, albumId) }
    }

    fun renameMedia(id: Long, newName: String) {
        viewModelScope.launch { repository.renameMedia(id, newName) }
    }

    fun exportToPublicGallery(item: MediaItem, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.exportToPublicGallery(item)
            onResult(success)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    // Selection functions
    fun toggleMediaSelection(id: Long) {
        val current = _selectedMediaIds.value.toMutableSet()
        if (current.contains(id)) {
            current.remove(id)
        } else {
            current.add(id)
        }
        _selectedMediaIds.value = current
    }

    fun selectAllMedia(ids: List<Long>) {
        _selectedMediaIds.value = ids.toSet()
    }

    fun clearMediaSelection() {
        _selectedMediaIds.value = emptySet()
    }

    fun batchToggleFavorite(ids: Set<Long>, isFavorite: Boolean) {
        viewModelScope.launch {
            ids.forEach { repository.toggleFavorite(it, isFavorite) }
            clearMediaSelection()
        }
    }

    fun batchMoveToTrash(ids: Set<Long>) {
        viewModelScope.launch {
            ids.forEach { repository.moveToTrash(it) }
            clearMediaSelection()
        }
    }

    fun batchExportToGallery(
        items: List<MediaItem>,
        onProgress: (Int, Int) -> Unit,
        onResult: (Int, Int) -> Unit
    ) {
        viewModelScope.launch {
            val (successCount, total) = repository.exportMultipleToPublicGallery(items, onProgress)
            clearMediaSelection()
            onResult(successCount, total)
        }
    }

    fun shareMultipleMedia(
        context: Context,
        scope: CoroutineScope,
        items: List<MediaItem>,
        onDone: () -> Unit
    ) {
        scope.launch(Dispatchers.IO) {
            try {
                val uris = ArrayList<Uri>()
                for (item in items) {
                    val tempFile = EncryptionManager.getDecryptedTempFile(context, item.encryptedFilePath, item.mimeType)
                    if (tempFile != null && tempFile.exists()) {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            tempFile
                        )
                        uris.add(uri)
                    }
                }
                if (uris.isNotEmpty()) {
                    val mimeType = if (items.all { it.mediaType == items.first().mediaType }) items.first().mimeType else "*/*"
                    val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = mimeType
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "Share ${items.size} Items")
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
}
