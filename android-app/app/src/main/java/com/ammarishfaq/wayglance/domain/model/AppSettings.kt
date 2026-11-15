package com.ammarishfaq.wayglance.domain.model

import com.ammarishfaq.wayglance.core.common.Constants

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val deviceHost: String = Constants.DEFAULT_DEVICE_HOST,
    val devicePort: Int = Constants.DEFAULT_WS_PORT,
    val tileUrlTemplate: String = Constants.DEFAULT_TILE_URL_TEMPLATE,
    val tileAttribution: String = Constants.ATTRIBUTION,
    val geocodeBaseUrl: String = Constants.DEFAULT_GEOCODE_BASE_URL,
    val routeBaseUrl: String = Constants.DEFAULT_ROUTE_BASE_URL,
    val userAgent: String = Constants.DEFAULT_USER_AGENT,
    val panelType: PanelType = PanelType.MONO_128x64,
    val invertDither: Boolean = true,
    val ditherMap: Boolean = false,
    val autoSend: Boolean = true,
    val onboardingCompleted: Boolean = false
)
