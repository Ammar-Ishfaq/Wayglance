package com.ammarishfaq.wayglance.data.repository

import com.ammarishfaq.wayglance.data.local.AppPreferences
import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.PanelType
import com.ammarishfaq.wayglance.domain.model.ThemeMode
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val prefs: AppPreferences
) : SettingsRepository {

    override val settings: Flow<AppSettings> = prefs.settings

    override suspend fun current(): AppSettings = prefs.settings.first()

    override suspend fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    override suspend fun setDevice(host: String, port: Int, pairingCode: String) {
        prefs.setDevice(host, port, pairingCode)
    }

    override suspend fun setTileSource(urlTemplate: String, attribution: String) {
        prefs.setTileSource(urlTemplate, attribution)
    }

    override suspend fun setGeocodeBaseUrl(url: String) {
        prefs.setGeocodeBaseUrl(url)
    }

    override suspend fun setRouteBaseUrl(url: String) {
        prefs.setRouteBaseUrl(url)
    }

    override suspend fun setUserAgent(userAgent: String) {
        prefs.setUserAgent(userAgent)
    }

    override suspend fun setPanelType(panel: PanelType) {
        prefs.setPanelType(panel)
    }

    override suspend fun setInvertDither(invert: Boolean) {
        prefs.setInvertDither(invert)
    }

    override suspend fun setDitherMap(dither: Boolean) {
        prefs.setDitherMap(dither)
    }

    override suspend fun setAutoSend(autoSend: Boolean) {
        prefs.setAutoSend(autoSend)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        prefs.setOnboardingCompleted(completed)
    }
}
