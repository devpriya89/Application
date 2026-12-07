package com.unirc.gimbalbridge

import android.accessibilityservice.AccessibilityService
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/**
 * Gesture-injection foundation for a later calibrated Skydroid joystick bridge.
 * This service does not yet send gestures: target coordinates and safe touch/release
 * behavior must be calibrated on the actual UniRC display first.
 */
class GimbalAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no content collection.
    }

    override fun onInterrupt() {
        // No ongoing gesture to interrupt in this diagnostic build.
    }

    fun dispatchCalibratedTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        dispatchGesture(gesture, null, null)
    }
}
