package com.robolig.control.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.robolig.control.presentation.theme.BackgroundCard
import com.robolig.control.presentation.theme.NeonCyan
import com.robolig.control.presentation.theme.NeonGreen
import com.robolig.control.presentation.theme.NeonOrange
import com.robolig.control.presentation.theme.PrimaryCyan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TacticalJoystick(
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    maxRange: Dp = 50.dp,
    deadzone: Float = 0.1f,
    color: Color = PrimaryCyan,
    onPositionChange: (x: Float, y: Float) -> Unit
) {
    val density = LocalDensity.current
    val maxRangePx = with(density) { maxRange.toPx() }
    val sizePx = with(density) { size.toPx() }

    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(offsetX, offsetY) {
        val normalizedX = (offsetX / maxRangePx).coerceIn(-1f, 1f)
        val normalizedY = (offsetY / maxRangePx).coerceIn(-1f, 1f)

        val deadzoneX = if (kotlin.math.abs(normalizedX) < deadzone) 0f else normalizedX
        val deadzoneY = if (kotlin.math.abs(normalizedY) < deadzone) 0f else normalizedY

        onPositionChange(deadzoneX, deadzoneY)
    }

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                // Outer ring with glow effect
                drawCircle(
                    color = color.copy(alpha = 0.3f),
                    radius = sizePx / 2,
                    center = center
                )

                // Grid rings
                for (i in 1..3) {
                    drawCircle(
                        color = color.copy(alpha = 0.1f * i),
                        radius = (sizePx / 2) * (i / 4f),
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Crosshair
                drawLine(
                    color = color.copy(alpha = 0.3f),
                    start = Offset(center.x, center.y - sizePx / 2 + 10),
                    end = Offset(center.x, center.y + sizePx / 2 - 10),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = color.copy(alpha = 0.3f),
                    start = Offset(center.x - sizePx / 2 + 10, center.y),
                    end = Offset(center.x + sizePx / 2 - 10, center.y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isDragging = 1f },
                    onDragEnd = {
                        isDragging = 0f
                        offsetX = 0f
                        offsetY = 0f
                    },
                    onDragCancel = {
                        isDragging = 0f
                        offsetX = 0f
                        offsetY = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()

                    val newX = offsetX + dragAmount.x
                    val newY = offsetY + dragAmount.y

                    val distance = hypot(newX, newY)
                    val maxDist = maxRangePx

                    if (distance <= maxDist) {
                        offsetX = newX
                        offsetY = newY
                    } else {
                        val angle = atan2(newY, newX)
                        offsetX = cos(angle) * maxDist
                        offsetY = sin(angle) * maxDist
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Joystick handle
        Box(
            modifier = Modifier
                .size(size * 0.4f)
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = 0.8f),
                            color.copy(alpha = 0.4f)
                        )
                    ),
                    shape = CircleShape
                )
                .drawBehind {
                    // Inner highlight
                    drawCircle(
                        color = Color.White.copy(alpha = 0.3f),
                        radius = size.width / 6,
                        center = Offset(size.width / 3, size.height / 3)
                    )
                }
        )
    }
}

@Composable
fun DPadControl(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    onDirectionChange: (x: Float, y: Float) -> Unit
) {
    val buttonSize = size / 3

    var activeX by remember { mutableFloatStateOf(0f) }
    var activeY by remember { mutableFloatStateOf(0f) }

    fun updateDirection() {
        onDirectionChange(activeX, activeY)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Up
        DPadButton(
            modifier = Modifier.align(Alignment.TopCenter),
            size = buttonSize,
            isActive = activeY < 0,
            color = NeonGreen,
            onPress = { activeY = -1f; updateDirection() },
            onRelease = { activeY = 0f; updateDirection() }
        )

        // Down
        DPadButton(
            modifier = Modifier.align(Alignment.BottomCenter),
            size = buttonSize,
            isActive = activeY > 0,
            color = NeonGreen,
            onPress = { activeY = 1f; updateDirection() },
            onRelease = { activeY = 0f; updateDirection() }
        )

        // Left
        DPadButton(
            modifier = Modifier.align(Alignment.CenterStart),
            size = buttonSize,
            isActive = activeX < 0,
            color = NeonGreen,
            onPress = { activeX = -1f; updateDirection() },
            onRelease = { activeX = 0f; updateDirection() }
        )

        // Right
        DPadButton(
            modifier = Modifier.align(Alignment.CenterEnd),
            size = buttonSize,
            isActive = activeX > 0,
            color = NeonGreen,
            onPress = { activeX = 1f; updateDirection() },
            onRelease = { activeX = 0f; updateDirection() }
        )

        // Center indicator
        Box(
            modifier = Modifier
                .size(buttonSize * 0.5f)
                .background(
                    color = if (activeX != 0f || activeY != 0f)
                        NeonGreen.copy(alpha = 0.5f)
                    else
                        BackgroundCard,
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun DPadButton(
    modifier: Modifier = Modifier,
    size: Dp,
    isActive: Boolean,
    color: Color,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    val backgroundColor = if (isActive) color.copy(alpha = 0.6f) else BackgroundCard

    Box(
        modifier = modifier
            .size(size)
            .background(
                color = backgroundColor,
                shape = MaterialTheme.shapes.small
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onPress() },
                    onDragEnd = { onRelease() },
                    onDragCancel = { onRelease() }
                ) { _, _ -> }
            }
    )
}

@Composable
fun ThrottleSlider(
    modifier: Modifier = Modifier,
    value: Float,
    onValueChange: (Float) -> Unit,
    color: Color = NeonOrange,
    label: String = "THR"
) {
    Box(
        modifier = modifier
            .size(width = 60.dp, height = 200.dp)
            .background(BackgroundCard, MaterialTheme.shapes.small)
    ) {
        // Value indicator
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val barHeight = size.height * kotlin.math.abs(value)
                    val barY = if (value >= 0) {
                        center.y - barHeight
                    } else {
                        center.y
                    }

                    drawRect(
                        color = color.copy(alpha = 0.6f),
                        topLeft = Offset(0f, barY),
                        size = androidx.compose.ui.geometry.Size(size.width, barHeight)
                    )

                    // Center line
                    drawLine(
                        color = Color.White.copy(alpha = 0.5f),
                        start = Offset(0f, center.y),
                        end = Offset(size.width, center.y),
                        strokeWidth = 2f
                    )
                }
        )
    }
}
