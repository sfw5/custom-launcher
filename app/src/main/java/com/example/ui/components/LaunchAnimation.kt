package com.example.ui.components

import android.graphics.Rect
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import kotlin.math.roundToInt

/**
 * Records the screen bounds and host View of the most recently tapped app icon so
 * external app launches can use native Android clip-reveal / scale-up transitions
 * originating directly from the tapped icon.
 */
class LaunchOriginRecorder {
    var lastView: View? = null
        private set
    var lastBounds: Rect? = null
        private set

    fun record(view: View?, topLeftInRoot: Offset, sizePx: Offset) {
        if (view == null || sizePx.x <= 0f || sizePx.y <= 0f) {
            lastView = null
            lastBounds = null
            return
        }
        val left = topLeftInRoot.x.roundToInt()
        val top = topLeftInRoot.y.roundToInt()
        val right = (topLeftInRoot.x + sizePx.x).roundToInt()
        val bottom = (topLeftInRoot.y + sizePx.y).roundToInt()
        lastView = view
        lastBounds = Rect(left, top, right, bottom)
    }

    fun consume(): Pair<View?, Rect?> {
        val result = lastView to lastBounds
        lastView = null
        lastBounds = null
        return result
    }
}

val LocalLaunchOriginRecorder = staticCompositionLocalOf<LaunchOriginRecorder?> { null }
