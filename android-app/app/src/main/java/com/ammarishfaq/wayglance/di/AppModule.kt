package com.ammarishfaq.wayglance.di

import com.ammarishfaq.wayglance.data.remote.api.OsmApi
import com.ammarishfaq.wayglance.data.repository.RouteRepositoryImpl
import com.ammarishfaq.wayglance.data.repository.SettingsRepositoryImpl
import com.ammarishfaq.wayglance.domain.repository.RouteRepository
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository = impl

    @Provides
    @Singleton
    fun provideOsmApi(settingsRepository: SettingsRepository): OsmApi = OsmApi(settingsRepository)

    @Provides
    @Singleton
    fun provideRouteRepository(api: OsmApi): RouteRepository = RouteRepositoryImpl(api)
}
