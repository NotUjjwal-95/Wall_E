package com.walle.controller.transport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** Live transport for Wall-E's ESP32 access point at 192.168.4.1. */
class WebSocketRobotTransport(
    private val endpoint: String = "ws://192.168.4.1:81/"
) : RobotTransport {

    override val isSimulated: Boolean = false

    private val client = OkHttpClient.Builder()
        .pingInterval(5, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val _state = MutableStateFlow(
        RobotSnapshot(
            connectionState = ConnectionState.DISCONNECTED,
            frontDistanceCm = -1,
            rearDistanceCm = -1,
            stopReason = StopReason.DISCONNECTED,
            isSimulated = false
        )
    )
    override val state: StateFlow<RobotSnapshot> = _state.asStateFlow()

    @Volatile
    private var socket: WebSocket? = null

    override fun connect() {
        if (_state.value.connectionState == ConnectionState.CONNECTING ||
            _state.value.connectionState == ConnectionState.CONNECTED
        ) return

        _state.update { it.copy(connectionState = ConnectionState.CONNECTING) }
        val request = Request.Builder().url(endpoint).build()
        socket = client.newWebSocket(request, listener)
    }

    override fun disconnect() {
        sendStop(StopReason.DISCONNECTED)
        socket?.close(1000, "Operator disconnected")
        socket = null
        _state.update {
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                frontDistanceCm = -1, corners = "Sensor data unavailable", warning = "", edgeMask = 15,
                activeDirection = MotionDirection.STOP,
                appliedSpeedPercent = 0,
                stopReason = StopReason.DISCONNECTED
            )
        }
    }

    override fun sendMotionIntent(intent: MotionIntent) {
        sendJson(
            JSONObject()
                .put("type", "drive")
                .put("start", intent.start)
                .put("direction", intent.direction.name.lowercase())
                .put("speed", intent.speedPercent.coerceIn(0, 100))
        )
    }

    override fun sendStop(reason: StopReason) {
        sendJson(
            JSONObject()
                .put("type", "stop")
                .put("reason", reason.name.lowercase())
        )
    }

    override fun triggerEmergencyStop() {
        sendJson(JSONObject().put("type", "estop").put("active", true))
    }

    override fun releaseEmergencyStop() {
        sendJson(JSONObject().put("type", "estop").put("active", false))
    }

    override fun dispose() {
        disconnect()
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }

    private fun sendJson(json: JSONObject) {
        val sent = socket?.send(json.toString()) == true
        if (!sent && _state.value.connectionState == ConnectionState.CONNECTED) {
            _state.update {
                it.copy(
                    connectionState = ConnectionState.LINK_LOST,
                    frontDistanceCm = -1, corners = "Sensor data unavailable", warning = "", edgeMask = 15,
                    activeDirection = MotionDirection.STOP,
                    appliedSpeedPercent = 0,
                    stopReason = StopReason.WATCHDOG
                )
            }
        }
    }

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            if (webSocket !== socket) return
            sendJson(JSONObject().put("type", "hello").put("client", "android"))
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            if (webSocket !== socket) return
            val message = runCatching { JSONObject(text) }.getOrNull() ?: return
            if (message.optString("type") != "telemetry") return

            val raw = message.optJSONObject("irRaw") ?: return
            val labels = listOf("FL", "FR", "RL", "RR")
            val corners = listOf("frontLeft", "frontRight", "rearLeft", "rearRight")
                .mapIndexed { i, key -> "${labels[i]} ${raw.optInt(key, -1)}" }.joinToString("    ")
            val cm = message.optDouble("frontDistanceCm", -1.0)
            val direction = when (message.optString("direction")) {
                "forward" -> MotionDirection.FORWARD
                "backward" -> MotionDirection.BACKWARD
                "left" -> MotionDirection.LEFT
                "right" -> MotionDirection.RIGHT
                else -> MotionDirection.STOP
            }
            val reason = when (message.optString("interventionReason")) {
                "watchdog" -> StopReason.WATCHDOG
                "emergency_stop" -> StopReason.EMERGENCY_STOP
                "disconnected" -> StopReason.DISCONNECTED
                "released" -> StopReason.RELEASED
                else -> StopReason.IDLE
            }

            _state.update {
                it.copy(
                    connectionState = ConnectionState.CONNECTED,
                    activeDirection = direction,
                    appliedSpeedPercent = message.optInt("speed", 0).coerceIn(0, 100),
                    frontDistanceCm = if (cm.isFinite() && cm > 0) cm.roundToInt() else -1,
                    corners = corners,
                    warning = message.optString("warning", ""),
                    edgeMask = message.optInt("edgeMask", 15),
                    forwardBlocked = !cm.isFinite() || cm <= 25,
                    rearDistanceCm = -1,
                    emergencyStopActive = message.optBoolean("emergencyStop", false),
                    watchdogTimeoutMs = message.optLong("watchdogTimeoutMs", WATCHDOG_TIMEOUT_MS),
                    timeSinceLastUpdateMs = message.optLong("commandAgeMs", 0L),
                    stopReason = reason,
                    isSimulated = false
                )
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            if (webSocket !== socket) return
            webSocket.close(code, reason)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            if (webSocket !== socket) return
            socket = null
            _state.update {
                it.copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    frontDistanceCm = -1, corners = "Sensor data unavailable", warning = "", edgeMask = 15,
                    activeDirection = MotionDirection.STOP,
                    appliedSpeedPercent = 0,
                    stopReason = StopReason.DISCONNECTED
                )
            }
        }

        override fun onFailure(webSocket: WebSocket, error: Throwable, response: Response?) {
            if (webSocket !== socket) return
            socket = null
            _state.update {
                it.copy(
                    connectionState = ConnectionState.LINK_LOST,
                    frontDistanceCm = -1, corners = "Sensor data unavailable", warning = "", edgeMask = 15,
                    activeDirection = MotionDirection.STOP,
                    appliedSpeedPercent = 0,
                    stopReason = StopReason.WATCHDOG
                )
            }
        }
    }
}
