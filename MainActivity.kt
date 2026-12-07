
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
    private lateinit var inputManager: InputManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inputManager =
            getSystemService(Context.INPUT_SERVICE) as InputManager

        inputManager.registerInputDeviceListener(this, null)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 22)
            setBackgroundColor(0xFF101820.toInt())
        }

        fun heading(text: String, size: Float): TextView {
            return TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(0, 8, 0, 8)
            }
        }

        status = heading("UNI RC GIMBAL BRIDGE", 24f)

        deviceInfo = heading(
            "Waiting for joystick input...",
            16f
        )

        values = heading(
            "X: 0.000     Y: 0.000\n" +
            "Z: 0.000     RZ: 0.000\n" +
            "RX: 0.000    RY: 0.000",
            24f
        )

        layout.addView(status)
        layout.addView(deviceInfo)
        layout.addView(values)

        val scanButton = Button(this).apply {
            text = "Refresh Input Devices"
            setOnClickListener {
                refreshDevices()
            }
        }

        layout.addView(scanButton)

        val accessibilityButton = Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }

        layout.addView(accessibilityButton)

        val instructions = heading(
            "HARDWARE INPUT TEST\n\n" +
            "1. Keep this application open.\n" +
            "2. Move the UniRC physical joystick.\n" +
            "3. Observe the X and Y values.\n\n" +
            "X = Horizontal movement\n" +
            "Y = Vertical movement\n\n" +
            "This diagnostic version does not transmit " +
            "gimbal commands.",
            15f
        )

        layout.addView(instructions)

        val scrollView = ScrollView(this)
        scrollView.addView(layout)

        setContentView(scrollView)

        refreshDevices()
    }

    override fun onGenericMotionEvent(
        event: MotionEvent
    ): Boolean {

        val joystickSource =
            event.isFromSource(InputDevice.SOURCE_JOYSTICK)

        val gamepadSource =
            event.isFromSource(InputDevice.SOURCE_GAMEPAD)

        if (
            event.action == MotionEvent.ACTION_MOVE &&
            (joystickSource || gamepadSource)
        ) {

            val device = event.device

            val x = readAxis(event, MotionEvent.AXIS_X)
            val y = readAxis(event, MotionEvent.AXIS_Y)
            val z = readAxis(event, MotionEvent.AXIS_Z)
            val rz = readAxis(event, MotionEvent.AXIS_RZ)
            val rx = readAxis(event, MotionEvent.AXIS_RX)
            val ry = readAxis(event, MotionEvent.AXIS_RY)

            runOnUiThread {

                deviceInfo.text =
                    "Device: ${device?.name ?: "Unknown"}\n" +
                    "Device ID: ${event.deviceId}"

                values.text = String.format(
                    Locale.US,
                    "X: %+.3f     Y: %+.3f\n" +
                    "Z: %+.3f     RZ: %+.3f\n" +
                    "RX: %+.3f    RY: %+.3f",
                    x, y, z, rz, rx, ry
                )

                status.text = "JOYSTICK INPUT DETECTED"
            }

            return true
        }

        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent
    ): Boolean {

        if (KeyEvent.isGamepadButton(keyCode)) {

            deviceInfo.text =
                "Button input: ${event.device?.name ?: "Unknown"}"

            status.text = "BUTTON INPUT DETECTED"

            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    private fun readAxis(
        event: MotionEvent,
        axis: Int
    ): Float {

        val raw = event.getAxisValue(axis)

        val range =
            event.device?.getMotionRange(axis, event.source)

        if (range == null) {
            return raw
        }

        return if (abs(raw) > range.flat) {
            raw
        } else {
            0f
        }
    }

    private fun refreshDevices() {

        val deviceIds = inputManager.inputDeviceIds

        val deviceLines = mutableListOf<String>()

        for (id in deviceIds) {

            val device = inputManager.getInputDevice(id)

            if (device != null) {

                val joystick =
                    (device.sources and InputDevice.SOURCE_JOYSTICK) != 0

                val gamepad =
                    (device.sources and InputDevice.SOURCE_GAMEPAD) != 0

                deviceLines.add(
                    "${device.name} | ID: $id | " +
                    "Joystick: $joystick | Gamepad: $gamepad"
                )
            }
        }

        deviceInfo.text = if (deviceLines.isEmpty()) {
            "No external input devices detected."
        } else {
            "ANDROID INPUT DEVICES:\n" +
            deviceLines.joinToString("\n")
        }
    }

    override fun onInputDeviceAdded(deviceId: Int) {
        refreshDevices()
    }

    override fun onInputDeviceRemoved(deviceId: Int) {
        refreshDevices()
    }

    override fun onInputDeviceChanged(deviceId: Int) {
        refreshDevices()
    }

    override fun onDestroy() {
        inputManager.unregisterInputDeviceListener(this)
        super.onDestroy()
    }
}
