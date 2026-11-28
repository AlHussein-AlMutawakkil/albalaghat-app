package com.example.balaghat_app.di

import com.example.balaghat_app.data.preferences.AppPreferencesRepositoryImpl
import com.example.balaghat_app.data.repository.ReportRepositoryImpl
import com.example.balaghat_app.data.repository.SourceRepositoryImpl
import com.example.balaghat_app.data.repository.TypeRepositoryImpl
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.repository.ReportRepository
import com.example.balaghat_app.domain.repository.SourceRepository
import com.example.balaghat_app.domain.repository.TypeRepository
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
    abstract fun bindTypeRepository(impl: TypeRepositoryImpl): TypeRepository

    @Binds
    @Singleton
    abstract fun bindSourceRepository(impl: SourceRepositoryImpl): SourceRepository

    @Binds
    @Singleton
    abstract fun bindReportRepository(impl: ReportRepositoryImpl): ReportRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: AppPreferencesRepositoryImpl): PreferencesRepository
}
