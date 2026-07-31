package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaItemDao {
    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND isHidden = 0 ORDER BY createdAt DESC")
    fun getAllVisibleMedia(): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND isHidden = 0 AND mediaType = :type ORDER BY createdAt DESC")
    fun getMediaByType(type: MediaType): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND isFavorite = 1 ORDER BY createdAt DESC")
    fun getFavoriteMedia(): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND isHidden = 1 ORDER BY createdAt DESC")
    fun getHiddenMedia(): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 1 ORDER BY deletedTimestamp DESC")
    fun getRecycledMedia(): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND albumId = :albumId ORDER BY createdAt DESC")
    fun getMediaByAlbum(albumId: Long): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items WHERE id = :id")
    suspend fun getMediaById(id: Long): MediaItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedia(item: MediaItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaList(items: List<MediaItem>): List<Long>

    @Update
    suspend fun updateMedia(item: MediaItem)

    @Query("UPDATE media_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE media_items SET isHidden = :isHidden WHERE id = :id")
    suspend fun setHidden(id: Long, isHidden: Boolean)

    @Query("UPDATE media_items SET isDeleted = 1, deletedTimestamp = :timestamp WHERE id = :id")
    suspend fun moveToTrash(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE media_items SET isDeleted = 0, deletedTimestamp = NULL WHERE id = :id")
    suspend fun restoreFromTrash(id: Long)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM media_items WHERE isDeleted = 1")
    suspend fun emptyTrash()

    @Query("SELECT COUNT(*) FROM media_items WHERE isDeleted = 0 AND mediaType = 'PHOTO'")
    fun getPhotoCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM media_items WHERE isDeleted = 0 AND mediaType = 'VIDEO'")
    fun getVideoCount(): Flow<Int>

    @Query("SELECT SUM(fileSize) FROM media_items WHERE isDeleted = 0")
    fun getTotalStorageUsed(): Flow<Long?>

    @Query("SELECT * FROM media_items WHERE isDeleted = 0 AND (fileName LIKE '%' || :query || '%' OR originalName LIKE '%' || :query || '%') ORDER BY createdAt DESC")
    fun searchMedia(query: String): Flow<List<MediaItem>>
}
