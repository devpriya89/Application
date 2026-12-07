package com.unirc.gimbalbridge

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.input.InputManager
import android.os.Bundle
import android.provider.Settings
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity(), InputManager.InputDeviceListener {
    private lateinit var status: TextView
    private lateinit var deviceInfo: TextView
    private lateinit var values: TextView
    private lateinit var instructions: TextView
    private lateinit var inputManager: InputManager
    private var lastDeviceId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        inputManager.registerInputDeviceListener(this, null)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 22)
            setBackgroundColor(0xFF101820.toInt())
        }

        fun heading(text: String, size: Float): TextView =
            TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(0, 8, 0, 8)
            }

        status = heading("UNI RC GIMBAL BRIDGE  ·  INPUT TEST", 22f)
        deviceInfo = heading("Input device: waiting for joystick input…", 16f)
        values = heading("X: 0.000     Y: 0.000\nCH8 candidate: 1500\nCH9 candidate: 1500", 24f)
        instructions = heading(
            "TEST: Keep this screen open. Move the UniRC physical stick left/right and up/down. " +
            "If Android exposes it to this app, live axis values will change.\n\n" +
            "This first build only detects input. It does not transmit RC channels or move the gimbal.",
            15f
        )

        layout.addView(status)
        layout.addView(deviceInfo)
        layout.addView(values)

        val scan = Button(this).apply {
            text = "Refresh connected input devices"
            setOnClickListener { refreshDevices() }
        }
        layout.addView(scan)

        val accessibility = Button(this).apply {
            text = "Open Accessibility settings (later gesture bridge)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        layout.addView(accessibility)
        layout.addView(instructions)

        val scroll = ScrollView(this).apply { addView(layout) }
        setContentView(scroll)
        refreshDevices()
    }

    override fun onResume() {
        super.onResume()
        window.decorView.isFocusableInTouchMode = true
        window.decorView.requestFocus()
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isJoystick && event.action == MotionEvent.ACTION_MOVE) {
            val device = event.device
            lastDeviceId = event.deviceId
            val x = axis(event, MotionEvent.AXIS_X)
            val y = axis(event, MotionEvent.AXIS_Y)
            val z = axis(event, MotionEvent.AXIS_Z)
            val rz = axis(event, MotionEvent.AXIS_RZ)
            val rx = axis(event, MotionEvent.AXIS_RX)
            val ry = axis(event, MotionEvent.AXIS_RY)

            runOnUiThread {
                deviceInfo.text = "Device: ${device?.name ?: "Unknown"}  |  ID: ${event.deviceId}"
                values.text = String.format(
                    Locale.US,
                    "X: %+.3f     Y: %+.3f\nZ: %+.3f     RZ: %+.3f\nRX: %+.3f    RY: %+.3f",
                    x, y, z, rz, rx, ry
                )
                status.text = "JOYSTICK EVENT RECEIVED"
            }
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.isGamepadButton) {
            deviceInfo.text = "Button event from: ${event.device?.name ?: "Unknown"}"
            status.text = "BUTTON EVENT RECEIVED: keyCode=$keyCode"
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun axis(event: MotionEvent, axis: Int): Float {
        val range = event.device?.getMotionRange(axis, event.source)
        val raw = event.getAxisValue(axis)
        if (range == null) return raw
        val flat = range.flat
        return if (abs(raw) > flat) raw else 0f
    }

    private fun refreshDevices() {
        val ids = inputManager.inputDeviceIds
        val lines = ids.mapNotNull { id ->
            val d = inputManager.getInputDevice(id) ?: return@mapNotNull null
            val joystick = (d.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            val gamepad = (d.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            "${d.name} (id=$id, joystick=$joystick, gamepad=$gamepad)"
        }
        if (lines.isEmpty()) {
            deviceInfo.text = "No external input devices reported by Android."
        } else {
            deviceInfo.text = "Android input devices:\n" + lines.joinToString("\n")
        }
    }

    override fun onInputDeviceAdded(deviceId: Int) = refreshDevices()
    override fun onInputDeviceRemoved(deviceId: Int) = refreshDevices()
    override fun onInputDeviceChanged(deviceId: Int) = refreshDevices()

    override fun onDestroy() {
        super.onDestroy()
        inputManager.unregisterInputDeviceListener(this)
    }
}
