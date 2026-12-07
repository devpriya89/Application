package com.unirc.gimbalbridge

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * UniRC Gimbal Bridge v0.2.0
 *
 * Receives MAVLink UDP forwarding from QGroundControl on UDP/14552.
 * Decodes MAVLink RC_CHANNELS (message ID 65) for display only.
 *
 * This diagnostic build does NOT send commands and does NOT move the gimbal.
 */
class MainActivity : Activity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private var receiverThread: Thread? = null
    private var statusView: TextView? = null
    private var packetView: TextView? = null
    private var channelsView: TextView? = null
    private var lastPacketAt = 0L
    private var packetCount = 0L
    private val channels = IntArray(18) { 0 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        startReceiver()
    }

    override fun onPause() {
        stopReceiver()
        super.onPause()
    }

    override fun onDestroy() {
        stopReceiver()
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF101820.toInt())
        }

        val title = TextView(this).apply {
            text = "UNIRC GIMBAL BRIDGE  v0.2.0"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
        }
        root.addView(title, matchWrap())

        statusView = TextView(this).apply {
            text = "Starting UDP receiver..."
            textSize = 17f
            setTextColor(0xFFFFC857.toInt())
            setPadding(0, 18, 0, 8)
        }
        root.addView(statusView, matchWrap())

        packetView = TextView(this).apply {
            text = "UDP port: 14552\\nMAVLink RC_CHANNELS packets: 0"
            textSize = 14f
            setTextColor(0xFFB8C7D9.toInt())
            setPadding(0, 4, 0, 18)
        }
        root.addView(packetView, matchWrap())

        val heading = TextView(this).apply {
            text = "LIVE RC CHANNELS"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 8, 0, 12)
        }
        root.addView(heading, matchWrap())

        channelsView = TextView(this).apply {
            text = channelText()
            textSize = 18f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextColor(0xFF7CFCB2.toInt())
            setLineSpacing(8f, 1f)
        }
        val scroll = ScrollView(this)
        scroll.addView(channelsView)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val note = TextView(this).apply {
            text = "READ-ONLY DIAGNOSTIC BUILD\\nThis app only reads RC channel telemetry. It does not control the C13 gimbal yet."
            textSize = 13f
            setTextColor(0xFFFFC857.toInt())
            setPadding(0, 18, 0, 0)
        }
        root.addView(note, matchWrap())
        setContentView(root)
    }

    private fun matchWrap(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

    private fun startReceiver() {
        if (!running.compareAndSet(false, true)) return
        receiverThread = Thread({
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress("0.0.0.0", UDP_PORT))
                    soTimeout = 1000
                }
                postStatus("Listening for QGroundControl MAVLink on UDP/$UDP_PORT")
                val buffer = ByteArray(4096)
                while (running.get()) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket.receive(packet)
                        val length = packet.length
                        if (length > 0) {
                            val bytes = packet.data.copyOfRange(packet.offset, packet.offset + length)
                            val decoded = decodeRcChannels(bytes)
                            if (decoded != null) {
                                synchronized(channels) {
                                    for (i in decoded.indices) channels[i] = decoded[i]
                                }
                                packetCount++
                                lastPacketAt = System.currentTimeMillis()
                                postUiUpdate()
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        val age = if (lastPacketAt == 0L) Long.MAX_VALUE
                                   else System.currentTimeMillis() - lastPacketAt
                        if (age > 3000L) postStatus("Waiting for RC_CHANNELS on UDP/$UDP_PORT")
                    }
                }
            } catch (e: Exception) {
                postStatus("UDP receiver error: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                socket?.close()
                running.set(false)
            }
        }, "MavlinkUdpReceiver").apply {
            isDaemon = true
            start()
        }
    }

    private fun stopReceiver() {
        running.set(false)
        receiverThread?.interrupt()
        receiverThread = null
    }

    private fun postStatus(message: String) {
        mainHandler.post {
            statusView?.text = message
            statusView?.setTextColor(
                if (message.startsWith("Receiving")) 0xFF7CFCB2.toInt()
                else 0xFFFFC857.toInt()
            )
        }
    }

    private fun postUiUpdate() {
        val copy = synchronized(channels) { channels.copyOf() }
        val count = packetCount
        mainHandler.post {
            statusView?.text = "Receiving MAVLink RC_CHANNELS"
            statusView?.setTextColor(0xFF7CFCB2.toInt())
            packetView?.text = "UDP port: $UDP_PORT\\nRC_CHANNELS packets: $count"
            channelsView?.text = channelText(copy)
        }
    }

    private fun channelText(values: IntArray = channels): String {
        val out = StringBuilder()
        for (i in values.indices) {
            out.append(String.format(Locale.US, "CH%02d   %4d µs", i + 1, values[i]))
            if (i != values.lastIndex) out.append('\\n')
        }
        return out.toString()
    }

    /**
     * Finds MAVLink frames in one UDP datagram and returns the newest
     * RC_CHANNELS payload (message ID 65), or null if none is present.
     * Supports MAVLink 1 and MAVLink 2 framing.
     */
    private fun decodeRcChannels(data: ByteArray): IntArray? {
        var newest: IntArray? = null
        var i = 0
        while (i < data.size) {
            val magic = data[i].toInt() and 0xFF
            if (magic == MAVLINK1_MAGIC && i + 8 <= data.size) {
                val payloadLength = data[i + 1].toInt() and 0xFF
                val frameLength = 6 + payloadLength + 2
                if (i + frameLength <= data.size) {
                    val messageId = data[i + 5].toInt() and 0xFF
                    if (messageId == RC_CHANNELS_ID && payloadLength >= RC_CHANNELS_MIN_LENGTH) {
                        newest = parseRcPayload(data, i + 6, payloadLength)
                    }
                    i += frameLength
                } else break
            } else if (magic == MAVLINK2_MAGIC && i + 12 <= data.size) {
                val payloadLength = data[i + 1].toInt() and 0xFF
                val incompatFlags = data[i + 2].toInt() and 0xFF
                val messageId = (data[i + 7].toInt() and 0xFF) or
                    ((data[i + 8].toInt() and 0xFF) shl 8) or
                    ((data[i + 9].toInt() and 0xFF) shl 16)
                val signatureLength = if ((incompatFlags and 0x01) != 0) 13 else 0
                val frameLength = 10 + payloadLength + 2 + signatureLength
                if (i + frameLength <= data.size) {
                    if (messageId == RC_CHANNELS_ID && payloadLength >= RC_CHANNELS_MIN_LENGTH) {
                        newest = parseRcPayload(data, i + 10, payloadLength)
                    }
                    i += frameLength
                } else break
            } else {
                i++
            }
        }
        return newest
    }

    private fun parseRcPayload(data: ByteArray, payloadOffset: Int, payloadLength: Int): IntArray {
        val result = IntArray(18)
        val count = minOf(18, (payloadLength - 5) / 2)
        val buffer = ByteBuffer.wrap(data, payloadOffset + 5, count * 2)
            .order(ByteOrder.LITTLE_ENDIAN)
        for (channel in 0 until count) {
            result[channel] = buffer.short.toInt() and 0xFFFF
        }
        return result
    }

    companion object {
        private const val UDP_PORT = 14552
        private const val MAVLINK1_MAGIC = 0xFE
        private const val MAVLINK2_MAGIC = 0xFD
        private const val RC_CHANNELS_ID = 65
        private const val RC_CHANNELS_MIN_LENGTH = 42
    }
}
