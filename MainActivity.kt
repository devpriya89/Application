package com.unirc.gimbalbridge

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
 * UniRC Gimbal Bridge v0.2.1
 *
 * Read-only MAVLink UDP receiver for QGroundControl forwarding.
 * Decodes RC_CHANNELS (message ID 65) from MAVLink 1 and MAVLink 2.
 */
class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    @Volatile private var receiverSocket: DatagramSocket? = null
    private var receiverThread: Thread? = null

    private lateinit var statusView: TextView
    private lateinit var infoView: TextView
    private lateinit var channelsView: TextView

    @Volatile private var packetCount = 0L
    @Volatile private var lastPacketTime = 0L
    private val channelValues = IntArray(18)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createScreen()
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

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            setBackgroundColor(0xFF101820.toInt())
        }

        val title = TextView(this).apply {
            text = "UNIRC GIMBAL BRIDGE  v0.2.1"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
        }
        root.addView(title, fullWidthWrap())

        statusView = TextView(this).apply {
            text = "Starting receiver..."
            textSize = 17f
            setTextColor(0xFFFFC857.toInt())
            setPadding(0, 16, 0, 6)
        }
        root.addView(statusView, fullWidthWrap())

        infoView = TextView(this).apply {
            text = "UDP listen port: $UDP_PORT\nRC_CHANNELS packets: 0"
            textSize = 14f
            setTextColor(0xFFB8C7D9.toInt())
            setPadding(0, 4, 0, 14)
        }
        root.addView(infoView, fullWidthWrap())

        val heading = TextView(this).apply {
            text = "LIVE RC CHANNELS"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 4, 0, 10)
        }
        root.addView(heading, fullWidthWrap())

        channelsView = TextView(this).apply {
            text = formatChannels(channelValues)
            textSize = 18f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextColor(0xFF7CFCB2.toInt())
            setLineSpacing(6f, 1f)
        }

        val scroll = ScrollView(this)
        scroll.addView(channelsView)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        val footer = TextView(this).apply {
            text = "READ-ONLY DIAGNOSTIC\nThis version receives channel telemetry only. It does not control the C13 gimbal."
            textSize = 13f
            setTextColor(0xFFFFC857.toInt())
            setPadding(0, 14, 0, 0)
        }
        root.addView(footer, fullWidthWrap())
        setContentView(root)
    }

    private fun fullWidthWrap(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun startReceiver() {
        if (!running.compareAndSet(false, true)) return

        receiverThread = Thread({
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null)
                socket.reuseAddress = true
                socket.bind(InetSocketAddress("0.0.0.0", UDP_PORT))
                socket.soTimeout = 1000
                receiverSocket = socket
                postStatus("Listening on UDP/$UDP_PORT")

                val buffer = ByteArray(4096)
                while (running.get()) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket.receive(packet)
                        val bytes = packet.data.copyOfRange(
                            packet.offset,
                            packet.offset + packet.length
                        )
                        val decoded = decodeRcChannels(bytes)
                        if (decoded != null) {
                            synchronized(channelValues) {
                                for (index in decoded.indices) {
                                    channelValues[index] = decoded[index]
                                }
                            }
                            packetCount += 1
                            lastPacketTime = System.currentTimeMillis()
                            postChannelUpdate()
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        val age = if (lastPacketTime == 0L) Long.MAX_VALUE
                        else System.currentTimeMillis() - lastPacketTime
                        if (age > 3000L) {
                            postStatus("Waiting for RC_CHANNELS on UDP/$UDP_PORT")
                        }
                    }
                }
            } catch (error: Exception) {
                if (running.get()) {
                    postStatus("UDP error: ${error.message ?: error.javaClass.simpleName}")
                }
            } finally {
                receiverSocket = null
                socket?.close()
                running.set(false)
            }
        }, "MavlinkUdpReceiver")

        receiverThread?.isDaemon = true
        receiverThread?.start()
    }

    private fun stopReceiver() {
        running.set(false)
        receiverSocket?.close()
        receiverSocket = null
        receiverThread?.interrupt()
        receiverThread = null
    }

    private fun postStatus(message: String) {
        handler.post {
            if (::statusView.isInitialized) {
                statusView.text = message
                statusView.setTextColor(
                    if (message.startsWith("Receiving")) 0xFF7CFCB2.toInt()
                    else 0xFFFFC857.toInt()
                )
            }
        }
    }

    private fun postChannelUpdate() {
        val snapshot = synchronized(channelValues) { channelValues.copyOf() }
        val count = packetCount
        handler.post {
            if (::statusView.isInitialized) {
                statusView.text = "Receiving MAVLink RC_CHANNELS"
                statusView.setTextColor(0xFF7CFCB2.toInt())
                infoView.text = "UDP listen port: $UDP_PORT\nRC_CHANNELS packets: $count"
                channelsView.text = formatChannels(snapshot)
            }
        }
    }

    private fun formatChannels(values: IntArray): String {
        val output = StringBuilder()
        for (index in values.indices) {
            output.append(
                String.format(
                    Locale.US,
                    "CH%02d   %4d µs",
                    index + 1,
                    values[index]
                )
            )
            if (index != values.lastIndex) {
                output.append('\n')
            }
        }
        return output.toString()
    }

    /**
     * Locate MAVLink frames in a UDP datagram. This diagnostic decoder does not
     * validate frame CRC; it identifies framing and extracts RC_CHANNELS payload.
     */
    private fun decodeRcChannels(data: ByteArray): IntArray? {
        var newest: IntArray? = null
        var offset = 0

        while (offset < data.size) {
            val magic = data[offset].toInt() and 0xFF

            if (magic == MAVLINK1_MAGIC) {
                if (offset + 8 > data.size) break
                val payloadLength = data[offset + 1].toInt() and 0xFF
                val frameLength = 6 + payloadLength + 2
                if (offset + frameLength > data.size) break

                val messageId = data[offset + 5].toInt() and 0xFF
                if (messageId == RC_CHANNELS_ID &&
                    payloadLength >= RC_CHANNELS_MIN_LENGTH
                ) {
                    newest = parseRcPayload(data, offset + 6, payloadLength)
                }
                offset += frameLength
            } else if (magic == MAVLINK2_MAGIC) {
                if (offset + 12 > data.size) break
                val payloadLength = data[offset + 1].toInt() and 0xFF
                val incompatFlags = data[offset + 2].toInt() and 0xFF
                val messageId =
                    (data[offset + 7].toInt() and 0xFF) or
                    ((data[offset + 8].toInt() and 0xFF) shl 8) or
                    ((data[offset + 9].toInt() and 0xFF) shl 16)
                val signatureLength = if ((incompatFlags and 0x01) != 0) 13 else 0
                val frameLength = 10 + payloadLength + 2 + signatureLength
                if (offset + frameLength > data.size) break

                if (messageId == RC_CHANNELS_ID &&
                    payloadLength >= RC_CHANNELS_MIN_LENGTH
                ) {
                    newest = parseRcPayload(data, offset + 10, payloadLength)
                }
                offset += frameLength
            } else {
                offset += 1
            }
        }
        return newest
    }

    private fun parseRcPayload(
        data: ByteArray,
        payloadOffset: Int,
        payloadLength: Int
    ): IntArray {
        val result = IntArray(18)
        val availableChannels = minOf(18, (payloadLength - 5) / 2)
        val byteBuffer = ByteBuffer.wrap(
            data,
            payloadOffset + 5,
            availableChannels * 2
        ).order(ByteOrder.LITTLE_ENDIAN)

        for (channel in 0 until availableChannels) {
            result[channel] = byteBuffer.short.toInt() and 0xFFFF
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
