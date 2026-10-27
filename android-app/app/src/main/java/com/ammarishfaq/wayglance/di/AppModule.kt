package com.ammarishfaq.wayglance.di

import com.ammarishfaq.wayglance.data.remote.api.OsmApi
import com.ammarishfaq.wayglance.data.repository.RouteRepositoryImpl
import com.ammarishfaq.wayglance.domain.repository.RouteRepository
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
    fun provideOsmApi(): OsmApi = OsmApi()

    @Provides
    @Singleton
    fun provideRouteRepository(api: OsmApi): RouteRepository = RouteRepositoryImpl(api)
}
