package com.independentapps.qrscanner.qa

import androidx.lifecycle.SavedStateHandle
import com.independentapps.qrscanner.core.navigation.ResultSessionStore
import com.independentapps.qrscanner.domain.model.AppThemeMode
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord
import com.independentapps.qrscanner.domain.model.UserPreferences
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import com.independentapps.qrscanner.domain.repository.UserPreferencesRepository
import com.independentapps.qrscanner.feature.favorites.FavoritesViewModel
import com.independentapps.qrscanner.feature.history.HistoryViewModel
import com.independentapps.qrscanner.feature.result.ResultViewModel
import com.independentapps.qrscanner.feature.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelStateAndNavigationRegressionTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeHistoryRepository : ScanHistoryRepository {
        private var nextId = 1L
        private val items = MutableStateFlow<List<ScanRecord>>(emptyList())

        override fun observeHistory(query: String, contentType: ContentType?, origin: RecordOrigin?): Flow<List<ScanRecord>> =
            items.map { list ->
                list.filter { rec ->
                    (query.isBlank() || rec.content.contains(query, ignoreCase = true)) &&
                        (contentType == null || rec.contentType == contentType) &&
                        (origin == null || rec.origin == origin)
                }.sortedByDescending { it.timestampMillis }
            }

        override fun observeFavorites(query: String): Flow<List<ScanRecord>> =
            items.map { list ->
                list.filter { it.isFavorite && (query.isBlank() || it.content.contains(query, ignoreCase = true)) }
                    .sortedByDescending { it.timestampMillis }
            }

        override fun observeRecord(id: Long): Flow<ScanRecord?> =
            items.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getRecordById(id: Long): ScanRecord? =
            items.value.firstOrNull { it.id == id }

        override suspend fun insertRecord(record: ScanRecord): Long {
            val assigned = if (record.id > 0L) record.id else nextId++
            val stored = record.copy(id = assigned)
            items.update { list -> list.filterNot { it.id == assigned } + stored }
            return assigned
        }

        override suspend fun setFavorite(id: Long, isFavorite: Boolean) {
            items.update { list -> list.map { if (it.id == id) it.copy(isFavorite = isFavorite) else it } }
        }

        override suspend fun deleteRecord(id: Long) {
            items.update { list -> list.filterNot { it.id == id } }
        }

        override suspend fun clearHistory() {
            items.value = emptyList()
        }
    }

    private class FakePreferencesRepository : UserPreferencesRepository {
        private val state = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = state
        override suspend fun setThemeMode(mode: AppThemeMode) { state.update { it.copy(themeMode = mode) } }
        override suspend fun setSaveHistory(enabled: Boolean) { state.update { it.copy(saveHistory = enabled) } }
        override suspend fun setAutoCopy(enabled: Boolean) { state.update { it.copy(autoCopy = enabled) } }
        override suspend fun setVibrateOnScan(enabled: Boolean) { state.update { it.copy(vibrateOnScan = enabled) } }
        override suspend fun setBeepOnScan(enabled: Boolean) { state.update { it.copy(beepOnScan = enabled) } }
    }

    @Test
    fun resultViewModelHandlesPersistedTransientStarringDeletionAndNotFound() = runTest(testDispatcher) {
        val repo = FakeHistoryRepository()
        val store = ResultSessionStore()

        // 1. Not found case
        val missingVm = ResultViewModel(SavedStateHandle(mapOf("recordId" to 999L)), repo, store)
        advanceUntilIdle()
        assertTrue(missingVm.uiState.value.notFound)

        // 2. Transient record (history disabled) -> starring persists it!
        store.putTransient(
            ScanRecord(
                content = "https://studio.example",
                barcodeFormat = BarcodeFormatType.QR_CODE,
                contentType = ContentType.URL,
                timestampMillis = 100L,
                origin = RecordOrigin.SCANNED
            )
        )
        val transientVm = ResultViewModel(SavedStateHandle(mapOf("recordId" to -1L)), repo, store)
        advanceUntilIdle()
        assertFalse(transientVm.uiState.value.isPersisted)
        assertNotNull(transientVm.uiState.value.parsedContent)

        transientVm.toggleFavorite()
        advanceUntilIdle()
        assertTrue(transientVm.uiState.value.isPersisted)
        assertTrue(transientVm.uiState.value.record!!.isFavorite)
        assertEquals(1, repo.observeFavorites().first().size)

        // 3. Delete persisted record invokes callback and removes from DB
        var deletedCallback = false
        transientVm.deleteRecord { deletedCallback = true }
        advanceUntilIdle()
        assertTrue(deletedCallback)
        assertTrue(repo.observeHistory().first().isEmpty())
    }

    @Test
    fun historyFavoritesAndSettingsViewModelsManageFiltersUndoAndPreferences() = runTest(testDispatcher) {
        val repo = FakeHistoryRepository()
        val prefs = FakePreferencesRepository()

        val id1 = repo.insertRecord(
            ScanRecord(content = "https://one.example", barcodeFormat = BarcodeFormatType.QR_CODE, contentType = ContentType.URL, timestampMillis = 1L, origin = RecordOrigin.SCANNED)
        )
        val id2 = repo.insertRecord(
            ScanRecord(content = "4006381333931", barcodeFormat = BarcodeFormatType.EAN_13, contentType = ContentType.PRODUCT, timestampMillis = 2L, origin = RecordOrigin.GENERATED, isFavorite = true)
        )

        val historyVm = HistoryViewModel(repo)
        val favVm = FavoritesViewModel(repo)
        val settingsVm = SettingsViewModel(prefs, repo)

        val hJob = launch { historyVm.uiState.collect {} }
        val fJob = launch { favVm.uiState.collect {} }
        val sJob = launch { settingsVm.preferences.collect {} }
        advanceUntilIdle()

        assertEquals(2, historyVm.uiState.value.records.size)
        assertEquals(1, favVm.uiState.value.favorites.size)

        // Filter by origin and query
        historyVm.selectOrigin(RecordOrigin.GENERATED)
        advanceUntilIdle()
        assertEquals(listOf(id2), historyVm.uiState.value.records.map { it.id })

        // Toggle off filter
        historyVm.selectOrigin(RecordOrigin.GENERATED)
        advanceUntilIdle()
        assertEquals(2, historyVm.uiState.value.records.size)

        // Delete & undo restore
        val rec1 = repo.getRecordById(id1)!!
        historyVm.deleteRecord(rec1)
        advanceUntilIdle()
        assertEquals(1, historyVm.uiState.value.records.size)
        historyVm.restoreRecord(rec1)
        advanceUntilIdle()
        assertEquals(2, historyVm.uiState.value.records.size)

        // Settings toggles & clear history
        settingsVm.setThemeMode(AppThemeMode.LIGHT)
        settingsVm.setSaveHistory(false)
        settingsVm.setAutoCopy(true)
        settingsVm.clearAllHistory()
        advanceUntilIdle()
        assertEquals(AppThemeMode.LIGHT, settingsVm.preferences.value.themeMode)
        assertFalse(settingsVm.preferences.value.saveHistory)
        assertTrue(settingsVm.preferences.value.autoCopy)
        assertTrue(historyVm.uiState.value.records.isEmpty())

        hJob.cancel()
        fJob.cancel()
        sJob.cancel()
    }
}
