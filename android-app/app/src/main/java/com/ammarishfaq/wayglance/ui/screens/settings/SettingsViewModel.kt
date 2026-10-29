package com.ammarishfaq.wayglance.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.ThemeMode
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }

    fun setDevice(host: String, port: Int) = viewModelScope.launch { settingsRepository.setDevice(host, port) }

    fun setTileSource(urlTemplate: String, attribution: String) =
        viewModelScope.launch { settingsRepository.setTileSource(urlTemplate, attribution) }

    fun setGeocodeBaseUrl(url: String) = viewModelScope.launch { settingsRepository.setGeocodeBaseUrl(url) }

    fun setRouteBaseUrl(url: String) = viewModelScope.launch { settingsRepository.setRouteBaseUrl(url) }

    fun setUserAgent(userAgent: String) = viewModelScope.launch { settingsRepository.setUserAgent(userAgent) }

    fun setInvertDither(invert: Boolean) = viewModelScope.launch { settingsRepository.setInvertDither(invert) }

    fun setAutoSend(autoSend: Boolean) = viewModelScope.launch { settingsRepository.setAutoSend(autoSend) }
}
