package com.independentapps.qrscanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanRecordDao {

    @Query(
        """
        SELECT * FROM scan_records
        WHERE (:query = '' OR content LIKE '%' || :query || '%' OR barcode_format LIKE '%' || :query || '%')
          AND (:contentType IS NULL OR content_type = :contentType)
          AND (:origin IS NULL OR origin = :origin)
        ORDER BY timestamp_millis DESC
        """
    )
    fun observeFiltered(
        query: String,
        contentType: String?,
        origin: String?
    ): Flow<List<ScanRecordEntity>>

    @Query(
        """
        SELECT * FROM scan_records
        WHERE is_favorite = 1
          AND (:query = '' OR content LIKE '%' || :query || '%' OR barcode_format LIKE '%' || :query || '%')
        ORDER BY timestamp_millis DESC
        """
    )
    fun observeFavorites(query: String): Flow<List<ScanRecordEntity>>

    @Query("SELECT * FROM scan_records WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ScanRecordEntity?>

    @Query("SELECT * FROM scan_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScanRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScanRecordEntity): Long

    @Query("UPDATE scan_records SET is_favorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM scan_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_records")
    suspend fun clearAll()
}
