package com.ammarishfaq.wayglance.domain.session

import android.util.Log
import com.ammarishfaq.wayglance.data.render.OledFrameDebug
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the most recent frame encoded for the OLED, so the app can show the user exactly what the
 * device is displaying (WYSIWYG with the panel). Works for both 1-bit mono and 4-bit grey panels.
 */
@Singleton
class OledPreviewStore @Inject constructor() {

    private val _frame = MutableStateFlow<OledFrame?>(null)
    val frame: StateFlow<OledFrame?> = _frame.asStateFlow()

    private val _instruction = MutableStateFlow("")
    val instruction: StateFlow<String> = _instruction.asStateFlow()

    private val _updatedAt = MutableStateFlow(0L)
    val updatedAt: StateFlow<Long> = _updatedAt.asStateFlow()

    fun publish(frame: OledFrame, instruction: String) {
        _frame.value = frame
        _instruction.value = instruction
        _updatedAt.value = System.currentTimeMillis()

        publishCount++
        if (publishCount <= 2) {
            if (frame.grey) {
                Log.d("OledFrame", "grey frame ${frame.bytes.size} bytes ${frame.width}x${frame.height}")
            } else {
                OledFrameDebug.log(frame.bytes, frame.width, frame.height)
                Log.d(
                    "OledFrame",
                    "lit ratio ${"%.3f".format(OledFrameDebug.litRatio(frame.bytes, frame.width, frame.height))}"
                )
            }
        }
    }

    private var publishCount = 0
}
