package com.walle.controller.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.walle.controller.ui.theme.WallEColors
import kotlin.math.roundToInt

private data class SpeedPreset(val label: String, val value: Int)

private val SPEED_PRESETS = listOf(
    SpeedPreset("Slow", 35),
    SpeedPreset("Cruise", 65),
    SpeedPreset("Max", 100)
)

@Composable
fun SpeedControl(
    speedPercent: Int,
    disabled: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WallEColors.Surface)
            .border(1.dp, WallEColors.Border, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "Motor Speed",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = WallEColors.TextPrimary
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = speedPercent.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    color = if (disabled) WallEColors.DisabledText else WallEColors.Amber
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = WallEColors.TextSecondary,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Slider(
            value = speedPercent.toFloat(),
            onValueChange = { raw ->
                val snapped = (raw / 5f).roundToInt() * 5
                onChange(snapped.coerceIn(0, 100))
            },
            valueRange = 0f..100f,
            steps = 19,
            enabled = !disabled,
            colors = SliderDefaults.colors(
                thumbColor = WallEColors.TextPrimary,
                activeTrackColor = WallEColors.Amber,
                inactiveTrackColor = Color(0xFF1C232D),
                disabledThumbColor = WallEColors.DisabledText,
                disabledActiveTrackColor = Color(0xFF52525B),
                disabledInactiveTrackColor = Color(0xFF171C24),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("0", "25", "50", "75", "100").forEach { tick ->
                Text(
                    text = tick,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = WallEColors.TextMuted
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SPEED_PRESETS.forEach { preset ->
                val selected = speedPercent == preset.value
                val bg = when {
                    disabled -> WallEColors.DisabledSurface
                    selected -> WallEColors.AmberDim
                    else -> WallEColors.ButtonSurface
                }
                val border = when {
                    disabled -> WallEColors.DisabledBorder
                    selected -> WallEColors.Amber.copy(alpha = 0.65f)
                    else -> Color(0xFF26303D)
                }
                val fg = when {
                    disabled -> WallEColors.DisabledText
                    selected -> WallEColors.AmberBright
                    else -> WallEColors.TextSecondary
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(1.dp, border, RoundedCornerShape(12.dp))
                        .clickable(enabled = !disabled) { onChange(preset.value) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${preset.label} · ${preset.value}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
