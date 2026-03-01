package com.yondalog.di

import com.yondalog.data.repository.ReadingLogRepositoryImpl
import com.yondalog.domain.ReadingLogRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindReadingLogRepository(
        impl: ReadingLogRepositoryImpl
    ): ReadingLogRepository
}
