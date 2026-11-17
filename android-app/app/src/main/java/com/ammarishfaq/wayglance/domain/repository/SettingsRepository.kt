package com.ammarishfaq.wayglance.domain.repository

import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.PanelType
import com.ammarishfaq.wayglance.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun current(): AppSettings
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDevice(host: String, port: Int, pairingCode: String)
    suspend fun setTileSource(urlTemplate: String, attribution: String)
    suspend fun setGeocodeBaseUrl(url: String)
    suspend fun setRouteBaseUrl(url: String)
    suspend fun setUserAgent(userAgent: String)
    suspend fun setPanelType(panel: PanelType)
    suspend fun setInvertDither(invert: Boolean)
    suspend fun setDitherMap(dither: Boolean)
    suspend fun setAutoSend(autoSend: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
}
