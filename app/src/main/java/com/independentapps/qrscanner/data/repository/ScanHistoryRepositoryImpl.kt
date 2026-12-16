package com.independentapps.qrscanner.data.repository

import com.independentapps.qrscanner.data.local.ScanRecordDao
import com.independentapps.qrscanner.data.local.toDomain
import com.independentapps.qrscanner.data.local.toEntity
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScanHistoryRepositoryImpl @Inject constructor(
    private val dao: ScanRecordDao
) : ScanHistoryRepository {

    override fun observeHistory(
        query: String,
        contentType: ContentType?,
        origin: RecordOrigin?
    ): Flow<List<ScanRecord>> = dao.observeFiltered(
        query = query.trim(),
        contentType = contentType?.name,
        origin = origin?.name
    ).map { entities -> entities.map { it.toDomain() } }

    override fun observeFavorites(query: String): Flow<List<ScanRecord>> =
        dao.observeFavorites(query = query.trim()).map { entities -> entities.map { it.toDomain() } }

    override fun observeRecord(id: Long): Flow<ScanRecord?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun getRecordById(id: Long): ScanRecord? =
        dao.getById(id)?.toDomain()

    override suspend fun insertRecord(record: ScanRecord): Long =
        dao.insert(record.toEntity())

    override suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        dao.updateFavorite(id = id, isFavorite = isFavorite)
    }

    override suspend fun deleteRecord(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clearHistory() {
        dao.clearAll()
    }
}
