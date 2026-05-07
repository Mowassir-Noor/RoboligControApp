package com.robolig.control.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robolig.control.domain.model.TelemetryData
import com.robolig.control.presentation.theme.BackgroundCard
import com.robolig.control.presentation.theme.BackgroundGlass
import com.robolig.control.presentation.theme.NeonCyan
import com.robolig.control.presentation.theme.NeonGreen
import com.robolig.control.presentation.theme.NeonOrange
import com.robolig.control.presentation.theme.NeonRed
import com.robolig.control.presentation.theme.PrimaryCyan
import com.robolig.control.presentation.theme.PrimaryGreen
import com.robolig.control.presentation.theme.PrimaryOrange
import com.robolig.control.presentation.theme.PrimaryRed
import com.robolig.control.presentation.theme.PrimaryYellow
import com.robolig.control.presentation.theme.StatusError
import com.robolig.control.presentation.theme.StatusOk
import com.robolig.control.presentation.theme.StatusWarn
import com.robolig.control.presentation.theme.TextPrimary
import com.robolig.control.presentation.theme.TextSecondary
import kotlin.math.absoluteValue

@Composable
fun TelemetryPanel(
    telemetry: TelemetryData?,
    fps: Int,
    bitrate: Int,
    latency: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(BackgroundGlass, RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header
            Text(
                text = "TELEMETRY",
                style = MaterialTheme.typography.labelMedium,
                color = PrimaryCyan
            )

            // Battery
            BatteryIndicator(
                voltage = telemetry?.batteryVoltage ?: 0.0,
                percentage = telemetry?.batteryPercentage ?: 0,
                isLow = telemetry?.isBatteryLow ?: false
            )

            // Signal
            SignalIndicator(
                strength = telemetry?.signalStrength ?: -100,
                packetLoss = telemetry?.packetLoss ?: 0
            )

            // Temperature
            TemperatureIndicator(
                temperature = telemetry?.motorTemp ?: 0,
                isHigh = telemetry?.isTempHigh ?: false
            )

            // Video stats
            VideoStatsIndicator(fps = fps, bitrate = bitrate)

            // Latency
            LatencyIndicator(latency = latency)
        }
    }
}

@Composable
private fun BatteryIndicator(
    voltage: Double,
    percentage: Int,
    isLow: Boolean
) {
    val color by animateColorAsState(
        targetValue = when {
            isLow -> NeonRed
            percentage < 50 -> NeonOrange
            else -> NeonGreen
        },
        animationSpec = tween(300),
        label = "battery_color"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Battery icon
        Box(
            modifier = Modifier
                .size(20.dp, 12.dp)
                .drawBehind {
                    // Battery outline
                    drawRect(
                        color = color,
                        topLeft = Offset(0f, 2f),
                        size = Size(size.width - 3f, size.height - 4f),
                        style = Stroke(width = 1.5f)
                    )
                    // Positive terminal
                    drawRect(
                        color = color,
                        topLeft = Offset(size.width - 3f, size.height / 2 - 2f),
                        size = Size(3f, 4f)
                    )
                    // Fill level
                    val fillWidth = (size.width - 6f) * (percentage / 100f)
                    drawRect(
                        color = color.copy(alpha = 0.6f),
                        topLeft = Offset(2f, 4f),
                        size = Size(fillWidth.coerceAtLeast(0f), size.height - 8f)
                    )
                }
        )

        Column {
            Text(
                text = "${voltage.format(1)}V",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = color
            )
            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SignalIndicator(strength: Int, packetLoss: Int) {
    val normalizedStrength = ((strength + 100).coerceIn(0, 70) / 70f).coerceIn(0f, 1f)
    val color = when {
        normalizedStrength > 0.6 -> NeonGreen
        normalizedStrength > 0.3 -> NeonOrange
        else -> NeonRed
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Signal bars
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            repeat(4) { index ->
                val barActive = normalizedStrength > (index / 4f)
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height((6 + index * 3).dp)
                        .background(
                            if (barActive) color else color.copy(alpha = 0.2f),
                            RoundedCornerShape(1.dp)
                        )
                )
            }
        }

        Column {
            Text(
                text = "${strength}dBm",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = color
            )
            if (packetLoss > 0) {
                Text(
                    text = "LOSS: $packetLoss%",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                    color = StatusError
                )
            }
        }
    }
}

@Composable
private fun TemperatureIndicator(temperature: Int, isHigh: Boolean) {
    val animatedTemp by animateFloatAsState(
        targetValue = temperature.toFloat(),
        animationSpec = tween(500),
        label = "temp"
    )

    val color = when {
        isHigh -> NeonRed
        temperature > 50 -> NeonOrange
        else -> NeonGreen
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Thermometer icon
        Box(
            modifier = Modifier
                .size(10.dp, 16.dp)
                .drawBehind {
                    // Tube
                    drawLine(
                        color = color,
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, size.height - 5f),
                        strokeWidth = 2f
                    )
                    // Bulb
                    drawCircle(
                        color = color,
                        radius = 4f,
                        center = Offset(size.width / 2, size.height - 4f)
                    )
                    // Fill level
                    val fillHeight = (temperature / 100f) * (size.height - 8f)
                    drawLine(
                        color = color.copy(alpha = 0.6f),
                        start = Offset(size.width / 2, size.height - 6f - fillHeight),
                        end = Offset(size.width / 2, size.height - 6f),
                        strokeWidth = 2f
                    )
                }
        )

        Text(
            text = "${animatedTemp.toInt()}°C",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
    }
}

@Composable
private fun VideoStatsIndicator(fps: Int, bitrate: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(NeonCyan, RoundedCornerShape(1.dp))
            )
            Text(
                text = "${fps}FPS",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = NeonCyan
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(PrimaryPurple, RoundedCornerShape(1.dp))
            )
            Text(
                text = "${bitrate}kbps",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = PrimaryPurple
            )
        }
    }
}

@Composable
private fun LatencyIndicator(latency: Int) {
    val color = when {
        latency < 50 -> NeonGreen
        latency < 150 -> NeonOrange
        else -> NeonRed
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Ping icon
        Box(
            modifier = Modifier
                .size(14.dp)
                .drawBehind {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 2f)
                    )
                    drawCircle(
                        color = color,
                        radius = 2f,
                        center = Offset(size.width, size.height / 2)
                    )
                }
        )

        Text(
            text = "${latency}ms",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
    }
}

@Composable
fun ConnectionStatusBar(
    isConnected: Boolean,
    isConnecting: Boolean,
    error: String?,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor, statusText) = when {
        error != null -> Triple(StatusError.copy(alpha = 0.2f), StatusError, "ERROR: $error")
        isConnecting -> Triple(PrimaryOrange.copy(alpha = 0.2f), PrimaryOrange, "CONNECTING...")
        isConnected -> Triple(StatusOk.copy(alpha = 0.2f), StatusOk, "CONNECTED")
        else -> Triple(TextSecondary.copy(alpha = 0.2f), TextSecondary, "OFFLINE")
    }

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Status dot
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(
                        if (isConnecting) PrimaryOrange else textColor,
                        CircleShape
                    )
            )

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = textColor
            )
        }
    }
}

@Composable
fun EmergencyStopButton(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (isActive) NeonRed else NeonRed.copy(alpha = 0.6f)

    Box(
        modifier = modifier
            .background(color, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = if (isActive) "E-STOP ACTIVE" else "EMERGENCY STOP",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = Color.White
        )
    }
}

@Composable
fun Speedometer(
    speed: Int,
    maxSpeed: Int = 100,
    modifier: Modifier = Modifier
) {
    val animatedSpeed by animateFloatAsState(
        targetValue = speed.toFloat(),
        animationSpec = tween(200),
        label = "speed"
    )

    val color = when {
        speed > maxSpeed * 0.8 -> NeonRed
        speed > maxSpeed * 0.6 -> NeonOrange
        else -> NeonGreen
    }

    Box(
        modifier = modifier
            .size(80.dp)
            .drawBehind {
                // Background arc
                drawArc(
                    color = BackgroundCard,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = 8f)
                )

                // Progress arc
                val sweep = (animatedSpeed / maxSpeed) * 270f
                drawArc(
                    color = color,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 8f)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${animatedSpeed.toInt()}",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimary
            )
            Text(
                text = "km/h",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 8.sp),
                color = TextSecondary
            )
        }
    }
}

@Composable
fun ServoGauge(
    label: String,
    value: Int,
    min: Int = 0,
    max: Int = 180,
    modifier: Modifier = Modifier
) {
    val progress = (value - min).toFloat() / (max - min)

    Column(modifier = modifier.width(60.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(2.dp))

        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = PrimaryCyan,
            trackColor = BackgroundCard
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "$value°",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = TextPrimary
        )
    }
}

private fun Double.format(decimals: Int): String = "%.${decimals}f".format(this)
