package com.yondalog.di

import android.content.Context
import androidx.room.Room
import com.yondalog.data.dao.BookDao
import com.yondalog.data.dao.CrossRefDao
import com.yondalog.data.dao.DeletedItemDao
import com.yondalog.data.dao.MemoDao
import com.yondalog.data.dao.MemoTagDao
import com.yondalog.data.db.AppDatabase
import com.yondalog.data.metadata.BookMetadataService
import com.yondalog.data.sync.SyncSettingsStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import androidx.work.WorkManager
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "yondalog.db")
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .addMigrations(AppDatabase.MIGRATION_2_3)
            .addMigrations(AppDatabase.MIGRATION_3_4)
            .addMigrations(AppDatabase.MIGRATION_4_5)
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideBookDao(database: AppDatabase): BookDao = database.bookDao()

    @Provides
    fun provideMemoDao(database: AppDatabase): MemoDao = database.memoDao()

    @Provides
    fun provideMemoTagDao(database: AppDatabase): MemoTagDao = database.memoTagDao()

    @Provides
    fun provideCrossRefDao(database: AppDatabase): CrossRefDao = database.crossRefDao()

    @Provides
    fun provideDeletedItemDao(database: AppDatabase): DeletedItemDao = database.deletedItemDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun provideBookMetadataService(
        client: OkHttpClient,
        json: Json
    ): BookMetadataService = BookMetadataService(client, json)

    @Provides
    @Singleton
    fun provideSyncSettingsStore(@ApplicationContext context: Context): SyncSettingsStore {
        return SyncSettingsStore(context)
    }

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
        return WorkManager.getInstance(context)
    }
}
