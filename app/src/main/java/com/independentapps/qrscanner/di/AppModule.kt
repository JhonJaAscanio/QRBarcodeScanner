package com.independentapps.qrscanner.di

import android.content.Context
import androidx.room.Room
import com.independentapps.qrscanner.core.monetization.AdPolicyManager
import com.independentapps.qrscanner.core.monetization.EntitlementRepository
import com.independentapps.qrscanner.core.monetization.FreeMvpEntitlementRepository
import com.independentapps.qrscanner.core.monetization.NoOpAdPolicyManager
import com.independentapps.qrscanner.data.local.QrScannerDatabase
import com.independentapps.qrscanner.data.local.ScanRecordDao
import com.independentapps.qrscanner.data.repository.ScanHistoryRepositoryImpl
import com.independentapps.qrscanner.data.repository.UserPreferencesRepositoryImpl
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import com.independentapps.qrscanner.domain.repository.UserPreferencesRepository
import com.independentapps.qrscanner.domain.scanner.ScanDeduplicator
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): QrScannerDatabase =
        Room.databaseBuilder(
            context,
            QrScannerDatabase::class.java,
            QrScannerDatabase.DATABASE_NAME
        ).build()

    @Provides
    fun provideScanRecordDao(database: QrScannerDatabase): ScanRecordDao =
        database.scanRecordDao()

    @Provides
    @Singleton
    fun provideScanDeduplicator(): ScanDeduplicator = ScanDeduplicator()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {

    @Binds
    @Singleton
    abstract fun bindScanHistoryRepository(
        impl: ScanHistoryRepositoryImpl
    ): ScanHistoryRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        impl: UserPreferencesRepositoryImpl
    ): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindEntitlementRepository(
        impl: FreeMvpEntitlementRepository
    ): EntitlementRepository

    @Binds
    @Singleton
    abstract fun bindAdPolicyManager(
        impl: NoOpAdPolicyManager
    ): AdPolicyManager
}
