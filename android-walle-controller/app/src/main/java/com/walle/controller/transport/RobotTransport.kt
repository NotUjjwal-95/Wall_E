package com.walle.controller.transport

import kotlinx.coroutines.flow.StateFlow

/**
 * Transport-agnostic contract for controlling the ESP32-based Wall-E robot.
 *
 * The live implementation uses Wall-E's JSON WebSocket protocol. The interface
 * remains transport-agnostic so the UI can still be previewed with mock data.
 */
enum class MotionDirection {
    STOP,
    FORWARD,
    BACKWARD,
    LEFT,
    RIGHT
}

enum class ConnectionState {
    CONNECTED,
    CONNECTING,
    DISCONNECTED,
    LINK_LOST
}

enum class StopReason {
    IDLE,
    RELEASED,
    WATCHDOG,
    EMERGENCY_STOP,
    DISCONNECTED
}

data class MotionIntent(
    val direction: MotionDirection,
    val speedPercent: Int,
    val issuedAtMs: Long,
    val start: Boolean = false
)

data class RobotSnapshot(
    val connectionState: ConnectionState = ConnectionState.CONNECTING,
    val activeDirection: MotionDirection = MotionDirection.STOP,
    val appliedSpeedPercent: Int = 0,
    val frontDistanceCm: Int = -1,
    val corners: String = "Waiting for sensor data",
    val warning: String = "",
    val edgeMask: Int = 15,
    val forwardBlocked: Boolean = true,
    val rearDistanceCm: Int = -1,
    val emergencyStopActive: Boolean = false,
    val watchdogTimeoutMs: Long = WATCHDOG_TIMEOUT_MS,
    val timeSinceLastUpdateMs: Long? = null,
    val stopReason: StopReason = StopReason.IDLE,
    val isSimulated: Boolean = true
)

interface RobotTransport {
    val state: StateFlow<RobotSnapshot>
    val isSimulated: Boolean

    fun connect()
    fun disconnect()
    fun sendMotionIntent(intent: MotionIntent)
    fun sendStop(reason: StopReason = StopReason.RELEASED)
    fun triggerEmergencyStop()
    fun releaseEmergencyStop()
    fun dispose()
}

const val WATCHDOG_TIMEOUT_MS = 500L
const val CONTROL_HEARTBEAT_MS = 150L
