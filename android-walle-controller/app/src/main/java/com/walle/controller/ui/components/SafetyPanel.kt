package com.walle.controller.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walle.controller.transport.ConnectionState
import com.walle.controller.transport.MotionDirection
import com.walle.controller.transport.StopReason
import com.walle.controller.ui.theme.WallEColors

fun connectionLabel(state: ConnectionState): String = when (state) {
    ConnectionState.CONNECTED -> "Connected"
    ConnectionState.CONNECTING -> "Connecting"
    ConnectionState.LINK_LOST -> "Link Lost"
    ConnectionState.DISCONNECTED -> "Disconnected"
}

@Composable
fun SafetyPanel(
    connectionState: ConnectionState,
    activeDirection: MotionDirection,
    stopReason: StopReason,
    watchdogTimeoutMs: Long,
    heartbeatIntervalMs: Long,
    timeSinceLastUpdateMs: Long?,
    simulateLinkDrop: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onToggleSimulateLinkDrop: (Boolean) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isConnected = connectionState == ConnectionState.CONNECTED
    val isMoving = activeDirection != MotionDirection.STOP
    val elapsedMs = timeSinceLastUpdateMs ?: 0L
    val watchdogFraction = (elapsedMs.toFloat() / watchdogTimeoutMs.toFloat()).coerceIn(0f, 1f)
    val isWatchdogTripped = stopReason == StopReason.WATCHDOG || connectionState == ConnectionState.LINK_LOST
    val barFraction = if (isConnected && (isMoving || isWatchdogTripped)) watchdogFraction else 0f

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Control Link & Safety",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WallEColors.TextPrimary
                )
                Text(
                    text = "Wall-E Wi-Fi · 192.168.4.1",
                    fontSize = 12.sp,
                    color = WallEColors.TextSecondary
                )
            }
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Close link and safety panel",
                        tint = WallEColors.TextSecondary
                    )
                }
            }
        }

        // Mock Connection Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(WallEColors.SurfaceWell)
                .border(1.dp, Color(0xFF1D2430), RoundedCornerShape(12.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ESP32 connection", fontSize = 11.sp, color = WallEColors.TextSecondary)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val iconTint = when (connectionState) {
                        ConnectionState.CONNECTED -> WallEColors.EmeraldText
                        ConnectionState.CONNECTING -> WallEColors.AmberBright
                        ConnectionState.LINK_LOST -> WallEColors.RedBright
                        ConnectionState.DISCONNECTED -> WallEColors.TextMuted
                    }
                    Icon(
                        Icons.Rounded.Sensors,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = connectionLabel(connectionState),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = WallEColors.TextPrimary
                    )
                }
            }

            val buttonBg = if (isConnected) WallEColors.ButtonSurface else WallEColors.Amber
            val buttonBorder = if (isConnected) WallEColors.ButtonBorder else WallEColors.AmberBright
            val buttonFg = if (isConnected) WallEColors.TextPrimary else WallEColors.Canvas

            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(buttonBg)
                    .border(1.dp, buttonBorder, RoundedCornerShape(12.dp))
                    .clickable(enabled = connectionState != ConnectionState.CONNECTING) {
                        if (isConnected) onDisconnect() else onConnect()
                    }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isConnected) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                    contentDescription = null,
                    tint = buttonFg,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isConnected) "Disconnect" else "Connect",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = buttonFg
                )
            }
        }

        // Simulated Watchdog & Link-Drop Test
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(WallEColors.SurfaceWell)
                .border(1.dp, Color(0xFF1D2430), RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ESP32 Watchdog Fail-Safe",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = WallEColors.TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Updates repeat every $heartbeatIntervalMs ms while held. Wall-E cuts drive after $watchdogTimeoutMs ms without updates.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = WallEColors.TextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        isWatchdogTripped -> "${elapsedMs.coerceAtMost(9999)} ms"
                        isMoving -> "${elapsedMs.coerceAtMost(watchdogTimeoutMs)} ms"
                        else -> "Standby"
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        isWatchdogTripped -> WallEColors.RedBright
                        isMoving -> WallEColors.EmeraldText
                        else -> WallEColors.TextSecondary
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF1A222D))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            when {
                                isWatchdogTripped -> WallEColors.RedBright
                                watchdogFraction > 0.7f -> WallEColors.AmberBright
                                else -> WallEColors.Emerald
                            }
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (simulateLinkDrop) WallEColors.AmberBright else WallEColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Simulate link drop",
                        fontSize = 12.sp,
                        color = WallEColors.TextPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                !isConnected -> WallEColors.DisabledSurface
                                simulateLinkDrop -> WallEColors.AmberDim
                                else -> WallEColors.ButtonSurface
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                !isConnected -> WallEColors.DisabledBorder
                                simulateLinkDrop -> WallEColors.Amber
                                else -> WallEColors.ButtonBorder
                            },
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable(enabled = isConnected) {
                            onToggleSimulateLinkDrop(!simulateLinkDrop)
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (simulateLinkDrop) "Paused Updates" else "Active",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            !isConnected -> WallEColors.DisabledText
                            simulateLinkDrop -> WallEColors.AmberBright
                            else -> WallEColors.TextSecondary
                        }
                    )
                }
            }

            if (isWatchdogTripped) {
                Text(
                    text = "Check Wi-Fi and reconnect before driving.",
                    fontSize = 12.sp,
                    color = WallEColors.RedSoft
                )
            }

            Text(
                text = "With the wheels raised, check each corner sensor before driving.",
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = WallEColors.TextMuted
            )
        }
    }
}
