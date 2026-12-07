
package com.unirc.gimbalbridge

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.input.InputManager
import android.os.Bundle
import android.provider.Settings
import android.view.InputDevice
import android.view.MotionEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity(), InputManager.InputDeviceListener {

    private lateinit var inputManager: InputManager
    private lateinit var deviceInfo: TextView
    private lateinit var status: TextView
    private lateinit var values: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inputManager =
            getSystemService(Context.INPUT_SERVICE) as InputManager

        inputManager.registerInputDeviceListener(this, null)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            setBackgroundColor(0xFF101820.toInt())
        }

        fun makeText(text: String, size: Float): TextView {
            return TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(0, 12, 0, 12)
            }
        }

        status = makeText("UNIRC GIMBAL BRIDGE", 24f)
        deviceInfo = makeText("Searching for input devices...", 16f)
        values = makeText("X: 0.000\nY: 0.000", 26f)

        layout.addView(status)
        layout.addView(deviceInfo)
        layout.addView(values)

        layout.addView(Button(this).apply {
            text = "Refresh devices"
            setOnClickListener { refreshDevices() }
        })

        layout.addView(Button(this).apply {
            text = "Accessibility settings"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        })

        layout.addView(makeText(
            "Keep this app open and move the physical UniRC joystick. " +
            "This version only detects input; it does not yet control the C13.",
            16f
        ))

        setContentView(ScrollView(this).apply {
            addView(layout)
        })

        refreshDevices()
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {

        val joystick =
            event.isFromSource(InputDevice.SOURCE_JOYSTICK) ||
            event.isFromSource(InputDevice.SOURCE_GAMEPAD)

        if (joystick && event.action == MotionEvent.ACTION_MOVE) {

            val x = readAxis(event, MotionEvent.AXIS_X)
            val y = readAxis(event, MotionEvent.AXIS_Y)
            val z = readAxis(event, MotionEvent.AXIS_Z)
            val rz = readAxis(event, MotionEvent.AXIS_RZ)

            deviceInfo.text =
                "Device: ${event.device?.name ?: "Unknown"}"

            values.text = String.format(
                Locale.US,
                "X: %+.3f\nY: %+.3f\nZ: %+.3f\nRZ: %+.3f",
                x, y, z, rz
            )

            status.text = "JOYSTICK INPUT DETECTED"
            return true
        }

        return super.onGenericMotionEvent(event)
    }

    private fun readAxis(event: MotionEvent, axis: Int): Float {
        val raw = event.getAxisValue(axis)
        val range = event.device?.getMotionRange(axis, event.source)

        return if (range != null && abs(raw) <= range.flat) {
            0f
        } else {
            raw
        }
    }

    private fun refreshDevices() {

        val ids: IntArray = inputManager.inputDeviceIds
        val lines = ArrayList<String>()

        for (id: Int in ids) {
            val device: InputDevice? =
                inputManager.getInputDevice(id)

            if (device != null) {
                lines.add(
                    "${device.name} | ID: $id | " +
                    "Sources: ${device.sources}"
                )
            }
        }

        deviceInfo.text = if (lines.size == 0) {
            "No external input devices detected."
        } else {
            lines.joinToString(separator = "\n")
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
