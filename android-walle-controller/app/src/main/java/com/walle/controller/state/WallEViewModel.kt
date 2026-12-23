package com.walle.controller.state

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.walle.controller.transport.CONTROL_HEARTBEAT_MS
import com.walle.controller.transport.ConnectionState
import com.walle.controller.transport.MotionDirection
import com.walle.controller.transport.MotionIntent
import com.walle.controller.transport.RobotSnapshot
import com.walle.controller.transport.RobotTransport
import com.walle.controller.transport.StopReason
import com.walle.controller.transport.WebSocketRobotTransport
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ControllerUiState(
    val snapshot: RobotSnapshot = RobotSnapshot(),
    val speedPercent: Int = 35,
    val heldDirection: MotionDirection = MotionDirection.STOP,
    val simulateLinkDrop: Boolean = false,
    val heartbeatIntervalMs: Long = CONTROL_HEARTBEAT_MS
)

class WallEViewModel(
    private val transport: RobotTransport = WebSocketRobotTransport()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ControllerUiState(snapshot = transport.state.value)
    )
    val uiState: StateFlow<ControllerUiState> = _uiState.asStateFlow()

    private var heartbeatJob: Job? = null

    init {
        viewModelScope.launch {
            transport.state.collect { snap ->
                _uiState.update { current ->
                    val clearedHold = if (snap.emergencyStopActive || snap.edgeMask != 0 ||
                        snap.connectionState != ConnectionState.CONNECTED ||
                        (snap.forwardBlocked && current.heldDirection == MotionDirection.FORWARD) ||
                        snap.stopReason == StopReason.WATCHDOG) {
                        stopHeartbeat()
                        MotionDirection.STOP
                    } else {
                        current.heldDirection
                    }
                    current.copy(
                        snapshot = snap,
                        heldDirection = clearedHold
                    )
                }
            }
        }
        transport.connect()
    }

    fun startMotion(direction: MotionDirection) {
        if (direction == MotionDirection.STOP) return
        val current = _uiState.value
        val snap = current.snapshot
        if (snap.connectionState != ConnectionState.CONNECTED || snap.emergencyStopActive ||
            snap.edgeMask != 0 || current.simulateLinkDrop || current.speedPercent == 0 ||
            (snap.forwardBlocked && direction == MotionDirection.FORWARD) ||
            current.heldDirection != MotionDirection.STOP) return

        _uiState.update { it.copy(heldDirection = direction) }
        transmitMotion(direction, current.speedPercent, start = true)
        startHeartbeat()
    }

    fun stopMotion(reason: StopReason = StopReason.RELEASED) {
        stopHeartbeat()
        val simulateDrop = _uiState.value.simulateLinkDrop
        _uiState.update { it.copy(heldDirection = MotionDirection.STOP) }
        if (!simulateDrop) {
            transport.sendStop(reason)
        }
    }

    fun setSpeedPercent(nextSpeed: Int) {
        val clamped = nextSpeed.coerceIn(0, 100)
        _uiState.update { it.copy(speedPercent = clamped) }
        val held = _uiState.value.heldDirection
        if (clamped == 0) stopMotion() else if (held != MotionDirection.STOP) {
            transmitMotion(held, clamped)
        }
    }

    fun triggerEmergencyStop() {
        stopHeartbeat()
        _uiState.update { it.copy(heldDirection = MotionDirection.STOP) }
        transport.triggerEmergencyStop()
    }

    fun releaseEmergencyStop() {
        transport.releaseEmergencyStop()
    }

    fun connect() {
        _uiState.update { it.copy(simulateLinkDrop = false) }
        transport.connect()
    }

    fun disconnect() {
        stopHeartbeat()
        _uiState.update { it.copy(heldDirection = MotionDirection.STOP) }
        transport.disconnect()
    }

    fun setSimulateLinkDrop(drop: Boolean) {
        _uiState.update { it.copy(simulateLinkDrop = drop) }
        stopHeartbeat()
        _uiState.update { it.copy(heldDirection = MotionDirection.STOP) }
    }

    private fun transmitMotion(direction: MotionDirection, speedPercent: Int, start: Boolean = false) {
        if (_uiState.value.simulateLinkDrop) return
        transport.sendMotionIntent(
            MotionIntent(
                direction = direction,
                speedPercent = speedPercent,
                issuedAtMs = SystemClock.elapsedRealtime(),
                start = start
            )
        )
    }

    private fun startHeartbeat() {
        stopHeartbeat()
        heartbeatJob = viewModelScope.launch {
            while (isActive) {
                delay(CONTROL_HEARTBEAT_MS)
                val current = _uiState.value
                if (current.heldDirection == MotionDirection.STOP) {
                    break
                }
                transmitMotion(current.heldDirection, current.speedPercent)
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    override fun onCleared() {
        stopHeartbeat()
        transport.dispose()
        super.onCleared()
    }
}
