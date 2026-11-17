package com.ammarishfaq.wayglance.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.PanelType
import com.ammarishfaq.wayglance.domain.model.ThemeMode
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _loaded = MutableStateFlow(false)

    /** True once the persisted settings have been read for the first time. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .onEach { _loaded.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun setOnboardingCompleted(completed: Boolean) =
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(completed) }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }

    fun setDevice(host: String, port: Int, pairingCode: String) =
        viewModelScope.launch { settingsRepository.setDevice(host, port, pairingCode) }

    fun setTileSource(urlTemplate: String, attribution: String) =
        viewModelScope.launch { settingsRepository.setTileSource(urlTemplate, attribution) }

    fun setGeocodeBaseUrl(url: String) = viewModelScope.launch { settingsRepository.setGeocodeBaseUrl(url) }

    fun setRouteBaseUrl(url: String) = viewModelScope.launch { settingsRepository.setRouteBaseUrl(url) }

    fun setUserAgent(userAgent: String) = viewModelScope.launch { settingsRepository.setUserAgent(userAgent) }

    fun setPanelType(panel: PanelType) = viewModelScope.launch { settingsRepository.setPanelType(panel) }

    fun setInvertDither(invert: Boolean) = viewModelScope.launch { settingsRepository.setInvertDither(invert) }

    fun setDitherMap(dither: Boolean) = viewModelScope.launch { settingsRepository.setDitherMap(dither) }

    fun setAutoSend(autoSend: Boolean) = viewModelScope.launch { settingsRepository.setAutoSend(autoSend) }
}
