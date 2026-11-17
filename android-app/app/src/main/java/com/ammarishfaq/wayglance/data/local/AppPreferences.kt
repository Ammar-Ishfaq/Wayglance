package com.ammarishfaq.wayglance.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.PanelType
import com.ammarishfaq.wayglance.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wayglance")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEVICE_HOST = stringPreferencesKey("device_host")
        val DEVICE_PORT = intPreferencesKey("device_port")
        val DEVICE_PAIRING_CODE = stringPreferencesKey("device_pairing_code")
        val TILE_URL = stringPreferencesKey("tile_url_template")
        val TILE_ATTRIBUTION = stringPreferencesKey("tile_attribution")
        val GEOCODE_BASE = stringPreferencesKey("geocode_base_url")
        val ROUTE_BASE = stringPreferencesKey("route_base_url")
        val USER_AGENT = stringPreferencesKey("user_agent")
        val PANEL_TYPE = stringPreferencesKey("panel_type")
        val INVERT_DITHER = booleanPreferencesKey("invert_dither")
        val DITHER_MAP = booleanPreferencesKey("dither_map")
        val AUTO_SEND = booleanPreferencesKey("auto_send")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            deviceHost = prefs[Keys.DEVICE_HOST] ?: Constants.DEFAULT_DEVICE_HOST,
            devicePort = prefs[Keys.DEVICE_PORT] ?: Constants.DEFAULT_WS_PORT,
            devicePairingCode = prefs[Keys.DEVICE_PAIRING_CODE] ?: "",
            tileUrlTemplate = prefs[Keys.TILE_URL] ?: Constants.DEFAULT_TILE_URL_TEMPLATE,
            tileAttribution = prefs[Keys.TILE_ATTRIBUTION] ?: Constants.ATTRIBUTION,
            geocodeBaseUrl = prefs[Keys.GEOCODE_BASE] ?: Constants.DEFAULT_GEOCODE_BASE_URL,
            routeBaseUrl = prefs[Keys.ROUTE_BASE] ?: Constants.DEFAULT_ROUTE_BASE_URL,
            userAgent = prefs[Keys.USER_AGENT] ?: Constants.DEFAULT_USER_AGENT,
            panelType = prefs[Keys.PANEL_TYPE]?.let { runCatching { PanelType.valueOf(it) }.getOrNull() }
                ?: PanelType.MONO_128x64,
            invertDither = prefs[Keys.INVERT_DITHER] ?: true,
            ditherMap = prefs[Keys.DITHER_MAP] ?: false,
            autoSend = prefs[Keys.AUTO_SEND] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) =
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }

    suspend fun setDevice(host: String, port: Int, pairingCode: String) = context.dataStore.edit {
        it[Keys.DEVICE_HOST] = host
        it[Keys.DEVICE_PORT] = port
        it[Keys.DEVICE_PAIRING_CODE] = pairingCode
    }

    suspend fun setTileSource(urlTemplate: String, attribution: String) = context.dataStore.edit {
        it[Keys.TILE_URL] = urlTemplate
        it[Keys.TILE_ATTRIBUTION] = attribution
    }

    suspend fun setGeocodeBaseUrl(url: String) = context.dataStore.edit { it[Keys.GEOCODE_BASE] = url }

    suspend fun setRouteBaseUrl(url: String) = context.dataStore.edit { it[Keys.ROUTE_BASE] = url }

    suspend fun setUserAgent(userAgent: String) = context.dataStore.edit { it[Keys.USER_AGENT] = userAgent }

    suspend fun setPanelType(panel: PanelType) = context.dataStore.edit { it[Keys.PANEL_TYPE] = panel.name }

    suspend fun setInvertDither(invert: Boolean) = context.dataStore.edit { it[Keys.INVERT_DITHER] = invert }

    suspend fun setDitherMap(dither: Boolean) = context.dataStore.edit { it[Keys.DITHER_MAP] = dither }

    suspend fun setAutoSend(autoSend: Boolean) = context.dataStore.edit { it[Keys.AUTO_SEND] = autoSend }

    suspend fun setOnboardingCompleted(completed: Boolean) =
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
}
