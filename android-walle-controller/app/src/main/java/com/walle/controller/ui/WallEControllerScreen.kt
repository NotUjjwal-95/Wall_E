package com.walle.controller.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.walle.controller.state.WallEViewModel
import com.walle.controller.transport.ConnectionState
import com.walle.controller.transport.StopReason
import com.walle.controller.ui.components.DirectionalPad
import com.walle.controller.transport.RobotSnapshot
import com.walle.controller.ui.components.SafetyPanel
import com.walle.controller.ui.components.SpeedControl
import com.walle.controller.ui.components.connectionLabel
import com.walle.controller.ui.theme.WallEColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallEControllerScreen(
    viewModel: WallEViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snap = uiState.snapshot
    val haptic = LocalHapticFeedback.current
    var showSafetySheet by remember { mutableStateOf(false) }

    // Always halt motion when the activity pauses or moves to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.stopMotion(StopReason.RELEASED)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopMotion(StopReason.RELEASED)
        }
    }

    val isDisconnected =
        snap.connectionState == ConnectionState.DISCONNECTED ||
            snap.connectionState == ConnectionState.CONNECTING ||
            snap.connectionState == ConnectionState.LINK_LOST
    val controlsDisabled = isDisconnected || snap.emergencyStopActive || snap.edgeMask != 0 || uiState.simulateLinkDrop
    val connectionColor = when (snap.connectionState) {
        ConnectionState.CONNECTED -> WallEColors.EmeraldText
        ConnectionState.CONNECTING -> WallEColors.AmberBright
        ConnectionState.LINK_LOST -> WallEColors.RedBright
        ConnectionState.DISCONNECTED -> WallEColors.TextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallEColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Wall-E",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = WallEColors.TextPrimary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (snap.connectionState == ConnectionState.CONNECTED) {
                        Icons.Rounded.Wifi
                    } else {
                        Icons.Rounded.WifiOff
                    },
                    contentDescription = null,
                    tint = connectionColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${connectionLabel(snap.connectionState)} · ${if (snap.isSimulated) "Mock" else "ESP32"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = connectionColor
                )
            }

            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF151A22))
                    .border(1.dp, Color(0xFF252F3D), RoundedCornerShape(12.dp))
                    .clickable { showSafetySheet = true }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = "Open link and safety settings",
                    tint = WallEColors.TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Link",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = WallEColors.TextPrimary
                )
            }
        }
        HorizontalDivider(color = Color(0xFF1C222C))

        // Responsive phone vs wide tablet layout
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWide = maxWidth >= 840.dp
            val short = maxHeight < 590.dp
            val phoneButton = minOf(92.dp, (maxWidth - 60.dp) / 3f, ((maxHeight - 390.dp) / 3f).coerceAtLeast(58.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (uiState.simulateLinkDrop) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WallEColors.AmberDim)
                            .border(1.dp, WallEColors.Amber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Control updates paused.",
                            fontSize = 12.sp,
                            color = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Resume",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WallEColors.AmberBright,
                            modifier = Modifier.clickable { viewModel.setSimulateLinkDrop(false) }
                        )
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            FloorPanel(snap)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WallEColors.Surface)
                                    .border(1.dp, WallEColors.Border, RoundedCornerShape(16.dp))
                                    .padding(18.dp)
                            ) {
                                SafetyPanel(
                                    connectionState = snap.connectionState,
                                    activeDirection = snap.activeDirection,
                                    stopReason = snap.stopReason,
                                    watchdogTimeoutMs = snap.watchdogTimeoutMs,
                                    heartbeatIntervalMs = uiState.heartbeatIntervalMs,
                                    timeSinceLastUpdateMs = snap.timeSinceLastUpdateMs,
                                    simulateLinkDrop = uiState.simulateLinkDrop,
                                    onConnect = viewModel::connect,
                                    onDisconnect = viewModel::disconnect,
                                    onToggleSimulateLinkDrop = viewModel::setSimulateLinkDrop
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1.05f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(WallEColors.Surface)
                                .border(1.dp, WallEColors.Border, RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            DirectionalPad(
                                activeDirection = snap.activeDirection,
                                heldDirection = uiState.heldDirection,
                                disabled = controlsDisabled,
                                emergencyStopActive = snap.emergencyStopActive,
                                onStart = viewModel::startMotion,
                                onStop = { viewModel.stopMotion(StopReason.RELEASED) },
                                buttonSize = 104.dp
                            )
                            SpeedControl(
                                speedPercent = uiState.speedPercent,
                                disabled = controlsDisabled,
                                onChange = viewModel::setSpeedPercent
                            )
                            EmergencyStopButton(
                                emergencyStopActive = snap.emergencyStopActive,
                                onTrigger = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.triggerEmergencyStop()
                                },
                                onRelease = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.releaseEmergencyStop()
                                }
                            )
                        }
                    }
                } else {
                    // Phone portrait layout
                    Column(
                        modifier = if (short) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FloorPanel(snap)
                            SpeedControl(
                                speedPercent = uiState.speedPercent,
                                disabled = controlsDisabled,
                                onChange = viewModel::setSpeedPercent
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            DirectionalPad(
                                activeDirection = snap.activeDirection,
                                heldDirection = uiState.heldDirection,
                                disabled = controlsDisabled,
                                emergencyStopActive = snap.emergencyStopActive,
                                onStart = viewModel::startMotion,
                                onStop = { viewModel.stopMotion(StopReason.RELEASED) },
                                buttonSize = phoneButton
                            )
                        }

                        EmergencyStopButton(
                            emergencyStopActive = snap.emergencyStopActive,
                            onTrigger = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.triggerEmergencyStop()
                            },
                            onRelease = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.releaseEmergencyStop()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSafetySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSafetySheet = false },
            sheetState = sheetState,
            containerColor = WallEColors.Surface,
            contentColor = WallEColors.TextPrimary
        ) {
            SafetyPanel(
                connectionState = snap.connectionState,
                activeDirection = snap.activeDirection,
                stopReason = snap.stopReason,
                watchdogTimeoutMs = snap.watchdogTimeoutMs,
                heartbeatIntervalMs = uiState.heartbeatIntervalMs,
                timeSinceLastUpdateMs = snap.timeSinceLastUpdateMs,
                simulateLinkDrop = uiState.simulateLinkDrop,
                onConnect = viewModel::connect,
                onDisconnect = viewModel::disconnect,
                onToggleSimulateLinkDrop = viewModel::setSimulateLinkDrop,
                onClose = { showSafetySheet = false },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            )
        }
    }
}

@Composable
private fun EmergencyStopButton(
    emergencyStopActive: Boolean,
    onTrigger: () -> Unit,
    onRelease: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (emergencyStopActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A222C))
                    .border(2.dp, WallEColors.Amber, RoundedCornerShape(16.dp))
                    .clickable(onClick = onRelease),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = WallEColors.AmberBright, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Release Emergency Stop",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = WallEColors.AmberBright
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ESP32 emergency-stop latch",
                fontSize = 11.sp,
                color = WallEColors.TextMuted,
                textAlign = TextAlign.Center
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(WallEColors.Red)
                    .border(1.dp, Color(0x99F87171), RoundedCornerShape(16.dp))
                    .clickable(onClick = onTrigger),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Dangerous, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Emergency Stop",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun FloorPanel(s: RobotSnapshot) {
    val live = s.connectionState == ConnectionState.CONNECTED
    val distance = if (live && s.frontDistanceCm >= 0) "${s.frontDistanceCm} cm" else "—"
    val message = when {
        !live -> "Waiting for Wall-E"
        s.warning.isNotBlank() -> s.warning
        else -> "Floor detected"
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(WallEColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Front  $distance", color = WallEColors.TextPrimary, fontSize = 15.sp)
            Text(if (live) "${s.activeDirection.name} · ${s.appliedSpeedPercent}%" else "—",
                color = WallEColors.TextSecondary, fontSize = 13.sp)
        }
        Text(if (live) s.corners else "FL –    FR –    RL –    RR –", color = WallEColors.TextPrimary,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 14.sp)
        Text(message, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            color = if (!live || s.warning.isNotBlank()) WallEColors.RedSoft else WallEColors.EmeraldText)
    }
}
