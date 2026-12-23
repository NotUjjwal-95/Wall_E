package com.walle.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walle.controller.transport.MotionDirection
import com.walle.controller.ui.theme.WallEColors

@Composable
fun DirectionalPad(
    activeDirection: MotionDirection,
    heldDirection: MotionDirection,
    disabled: Boolean,
    emergencyStopActive: Boolean,
    onStart: (MotionDirection) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 96.dp
) {
    val effectiveDirection = if (heldDirection != MotionDirection.STOP) heldDirection else activeDirection
    val centerText = when {
        emergencyStopActive -> "LOCKED"
        disabled -> "LOCKED"
        effectiveDirection == MotionDirection.FORWARD -> "FWD"
        effectiveDirection == MotionDirection.BACKWARD -> "BACK"
        effectiveDirection == MotionDirection.LEFT -> "LEFT"
        effectiveDirection == MotionDirection.RIGHT -> "RIGHT"
        else -> "READY"
    }
    val gap = 12.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Hold a direction button to drive, release to stop",
            fontSize = 12.sp,
            color = WallEColors.TextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp, start = 4.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            // Row 1: Forward
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                Spacer(Modifier.size(buttonSize))
                DirectionButton(
                    direction = MotionDirection.FORWARD,
                    label = "Forward",
                    isActive = effectiveDirection == MotionDirection.FORWARD && !disabled,
                    disabled = disabled,
                    size = buttonSize,
                    onStart = onStart,
                    onStop = onStop
                )
                Spacer(Modifier.size(buttonSize))
            }

            // Row 2: Left · Center Status · Right
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DirectionButton(
                    direction = MotionDirection.LEFT,
                    label = "Left",
                    isActive = effectiveDirection == MotionDirection.LEFT && !disabled,
                    disabled = disabled,
                    size = buttonSize,
                    onStart = onStart,
                    onStop = onStop
                )

                val centerBg = when {
                    emergencyStopActive -> Color(0x66450A0A)
                    effectiveDirection != MotionDirection.STOP && !disabled -> WallEColors.AmberDim
                    else -> Color(0xFF0E1217)
                }
                val centerBorder = when {
                    emergencyStopActive -> Color(0xB3991B1B)
                    effectiveDirection != MotionDirection.STOP && !disabled -> WallEColors.Amber.copy(alpha = 0.45f)
                    else -> Color(0xFF202733)
                }
                val centerFg = when {
                    emergencyStopActive -> WallEColors.RedSoft
                    effectiveDirection != MotionDirection.STOP && !disabled -> WallEColors.AmberBright
                    else -> WallEColors.TextSecondary
                }

                Box(
                    modifier = Modifier
                        .size(buttonSize - 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(centerBg)
                        .border(1.dp, centerBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (emergencyStopActive) {
                            Icon(
                                Icons.Rounded.Dangerous,
                                contentDescription = null,
                                tint = WallEColors.RedBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                        } else if (disabled) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = WallEColors.DisabledText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        Text(
                            text = centerText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = centerFg
                        )
                    }
                }

                DirectionButton(
                    direction = MotionDirection.RIGHT,
                    label = "Right",
                    isActive = effectiveDirection == MotionDirection.RIGHT && !disabled,
                    disabled = disabled,
                    size = buttonSize,
                    onStart = onStart,
                    onStop = onStop
                )
            }

            // Row 3: Backward
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                Spacer(Modifier.size(buttonSize))
                DirectionButton(
                    direction = MotionDirection.BACKWARD,
                    label = "Backward",
                    isActive = effectiveDirection == MotionDirection.BACKWARD && !disabled,
                    disabled = disabled,
                    size = buttonSize,
                    onStart = onStart,
                    onStop = onStop
                )
                Spacer(Modifier.size(buttonSize))
            }
        }
    }
}

@Composable
private fun DirectionButton(
    direction: MotionDirection,
    label: String,
    isActive: Boolean,
    disabled: Boolean,
    size: Dp,
    onStart: (MotionDirection) -> Unit,
    onStop: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val bgColor = when {
        disabled -> WallEColors.DisabledSurface
        isActive -> WallEColors.Amber
        else -> WallEColors.ButtonSurface
    }
    val borderColor = when {
        disabled -> WallEColors.DisabledBorder
        isActive -> Color(0xFFFCD34D)
        else -> WallEColors.ButtonBorder
    }
    val contentColor = when {
        disabled -> WallEColors.DisabledText
        isActive -> WallEColors.Canvas
        else -> WallEColors.TextPrimary
    }

    Box(
        modifier = Modifier
            .size(size)
            .scale(if (isActive) 0.96f else 1f)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .semantics {
                role = Role.Button
                contentDescription = "Hold to move $label"
            }
            .pointerInput(disabled, direction) {
                if (disabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val activePointerId = down.id
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStart(direction)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val tracked = event.changes.firstOrNull { it.id == activePointerId }
                            if (tracked == null || !tracked.pressed) {
                                break
                            }
                            tracked.consume()
                        }
                    } finally {
                        onStop()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DirectionArrowIcon(
                direction = direction,
                color = contentColor,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Custom Canvas arrow so Left/Right directions never auto-mirror in RTL locales.
 */
@Composable
private fun DirectionArrowIcon(
    direction: MotionDirection,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            when (direction) {
                MotionDirection.FORWARD -> {
                    moveTo(w * 0.50f, h * 0.80f)
                    lineTo(w * 0.50f, h * 0.22f)
                    moveTo(w * 0.24f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.76f, h * 0.46f)
                }
                MotionDirection.BACKWARD -> {
                    moveTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.50f, h * 0.78f)
                    moveTo(w * 0.24f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.80f)
                    lineTo(w * 0.76f, h * 0.54f)
                }
                MotionDirection.LEFT -> {
                    moveTo(w * 0.80f, h * 0.50f)
                    lineTo(w * 0.22f, h * 0.50f)
                    moveTo(w * 0.46f, h * 0.24f)
                    lineTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.46f, h * 0.76f)
                }
                MotionDirection.RIGHT -> {
                    moveTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.78f, h * 0.50f)
                    moveTo(w * 0.54f, h * 0.24f)
                    lineTo(w * 0.80f, h * 0.50f)
                    lineTo(w * 0.54f, h * 0.76f)
                }
                MotionDirection.STOP -> Unit
            }
        }
        drawPath(path, color = color, style = stroke)
    }
}
