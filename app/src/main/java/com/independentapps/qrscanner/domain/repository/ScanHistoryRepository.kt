package com.independentapps.qrscanner.domain.repository

import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord
import kotlinx.coroutines.flow.Flow

interface ScanHistoryRepository {
    fun observeHistory(
        query: String = "",
        contentType: ContentType? = null,
        origin: RecordOrigin? = null
    ): Flow<List<ScanRecord>>

    fun observeFavorites(query: String = ""): Flow<List<ScanRecord>>

    fun observeRecord(id: Long): Flow<ScanRecord?>

    suspend fun getRecordById(id: Long): ScanRecord?

    suspend fun insertRecord(record: ScanRecord): Long

    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    suspend fun deleteRecord(id: Long)

    suspend fun clearHistory()
}
