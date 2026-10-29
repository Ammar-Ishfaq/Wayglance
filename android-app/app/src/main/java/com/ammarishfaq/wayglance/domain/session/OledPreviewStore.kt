package com.ammarishfaq.wayglance.domain.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the most recent 1-bit frame that was encoded for the OLED, so the app can show the user
 * exactly what the device is displaying (WYSIWYG with the panel).
 */
@Singleton
class OledPreviewStore @Inject constructor() {

    private val _frame = MutableStateFlow<ByteArray?>(null)
    val frame: StateFlow<ByteArray?> = _frame.asStateFlow()

    private val _instruction = MutableStateFlow("")
    val instruction: StateFlow<String> = _instruction.asStateFlow()

    private val _updatedAt = MutableStateFlow(0L)
    val updatedAt: StateFlow<Long> = _updatedAt.asStateFlow()

    fun publish(frame: ByteArray, instruction: String) {
        _frame.value = frame
        _instruction.value = instruction
        _updatedAt.value = System.currentTimeMillis()
    }
}
