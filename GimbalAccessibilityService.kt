package com.unirc.gimbalbridge

import android.accessibilityservice.AccessibilityService
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/**
 * Gesture-injection foundation only.
 * No automatic gestures are sent in this diagnostic release.
 */
class GimbalAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally does not inspect screen contents.
    }

    override fun onInterrupt() {
        // No active gesture in this diagnostic release.
    }

    fun dispatchCalibratedTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(
                android.accessibilityservice.GestureDescription.StrokeDescription(
                    path, 0, 80
                )
            )
            .build()
        dispatchGesture(gesture, null, null)
    }
}
