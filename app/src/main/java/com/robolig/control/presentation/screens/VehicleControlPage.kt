package com.robolig.control.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.robolig.control.presentation.components.EmergencyStopButton
import com.robolig.control.presentation.components.Speedometer
import com.robolig.control.presentation.components.TacticalJoystick
import com.robolig.control.presentation.theme.BackgroundCard
import com.robolig.control.presentation.theme.BackgroundGlass
import com.robolig.control.presentation.theme.BackgroundPanel
import com.robolig.control.presentation.theme.NeonCyan
import com.robolig.control.presentation.theme.NeonGreen
import com.robolig.control.presentation.theme.NeonOrange
import com.robolig.control.presentation.theme.NeonRed
import com.robolig.control.presentation.theme.PrimaryBlue
import com.robolig.control.presentation.theme.PrimaryCyan
import com.robolig.control.presentation.theme.PrimaryGreen
import com.robolig.control.presentation.theme.PrimaryOrange
import com.robolig.control.presentation.theme.PrimaryRed
import com.robolig.control.presentation.theme.PrimaryYellow
import com.robolig.control.presentation.theme.TextPrimary
import com.robolig.control.presentation.theme.TextSecondary
import com.robolig.control.presentation.viewmodel.MainUiState
import com.robolig.control.presentation.viewmodel.MainViewModel

@Composable
fun VehicleControlPage(
    viewModel: MainViewModel,
    uiState: MainUiState
) {
    var boostActive by remember { mutableStateOf(false) }
    var brakeActive by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left sidebar - Controls
        Column(
            modifier = Modifier
                .width(180.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundPanel, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "TACTICAL",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = PrimaryCyan
                        )
                    )
                    Text(
                        text = "VEHICLE CONTROL",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = TextPrimary
                    )
                }
            }

            // Movement Joystick
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(BackgroundGlass, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "MOVEMENT",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    TacticalJoystick(
                        size = 140.dp,
                        maxRange = 45.dp,
                        deadzone = 0.08f,
                        color = if (boostActive) NeonOrange else NeonGreen,
                        onPositionChange = { x, y ->
                            // Y is throttle (inverted), X is steering
                            viewModel.updateVehicleControl(
                                throttle = -y, // Invert Y for natural control
                                steering = x
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Direction indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DirectionIndicator(
                            icon = Icons.Default.ArrowBack,
                            active = uiState.vehicleState.direction == VehicleState.Direction.LEFT,
                            label = "L"
                        )
                        DirectionIndicator(
                            icon = Icons.Default.ArrowForward,
                            active = uiState.vehicleState.direction == VehicleState.Direction.RIGHT,
                            label = "R"
                        )
                    }
                }
            }

            // Quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Boost button
                BoostButton(
                    active = boostActive,
                    onPress = {
                        boostActive = true
                        viewModel.setVehicleBoost(true)
                    },
                    onRelease = {
                        boostActive = false
                        viewModel.setVehicleBoost(false)
                    },
                    modifier = Modifier.weight(1f)
                )

                // Brake button
                BrakeButton(
                    active = brakeActive,
                    onPress = {
                        brakeActive = true
                        viewModel.setVehicleBrake(true)
                    },
                    onRelease = {
                        brakeActive = false
                        viewModel.setVehicleBrake(false)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Speedometer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundGlass, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Speedometer(
                    speed = uiState.telemetryData?.speed ?: 0,
                    maxSpeed = 100,
                    modifier = Modifier.size(80.dp)
                )
            }

            // Emergency Stop
            EmergencyStopButton(
                isActive = false,
                onClick = { viewModel.triggerEmergencyStop() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Center - Video Feed
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            PersistentVideoPanel(
                uiState = uiState,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Right sidebar - Status
        Column(
            modifier = Modifier
                .width(160.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Throttle indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(BackgroundGlass, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "THROTTLE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ThrottleBar(
                        value = uiState.vehicleState.throttle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }

            // Steering indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(BackgroundGlass, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "STEERING",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    SteeringBar(
                        value = uiState.vehicleState.steering,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Status indicators
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundGlass, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusIndicator(
                        label = "REVERSE",
                        active = uiState.vehicleState.isReversing,
                        color = PrimaryYellow
                    )
                    StatusIndicator(
                        label = "BRAKE",
                        active = uiState.vehicleState.isBraking,
                        color = PrimaryRed
                    )
                    StatusIndicator(
                        label = "BOOST",
                        active = uiState.vehicleState.isBoostActive,
                        color = PrimaryOrange
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectionIndicator(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    label: String
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(
                if (active) NeonGreen.copy(alpha = 0.3f) else BackgroundCard,
                RoundedCornerShape(4.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) NeonGreen else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun BoostButton(
    active: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (active) NeonOrange else PrimaryOrange

    Box(
        modifier = modifier
            .height(56.dp)
            .background(
                brush = if (active)
                    Brush.verticalGradient(listOf(color, color.copy(alpha = 0.6f)))
                else
                    Brush.verticalGradient(listOf(color.copy(alpha = 0.6f), color.copy(alpha = 0.3f))),
                shape = RoundedCornerShape(8.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = "Boost",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "BOOST",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        }
    }
}

@Composable
private fun BrakeButton(
    active: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (active) NeonRed else PrimaryRed

    Box(
        modifier = modifier
            .height(56.dp)
            .background(
                brush = if (active)
                    Brush.verticalGradient(listOf(color, color.copy(alpha = 0.6f)))
                else
                    Brush.verticalGradient(listOf(color.copy(alpha = 0.6f), color.copy(alpha = 0.3f))),
                shape = RoundedCornerShape(8.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = "Brake",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "BRAKE",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        }
    }
}

@Composable
private fun ThrottleBar(
    value: Float,
    modifier: Modifier = Modifier
) {
    val normalizedValue = value.coerceIn(-1f, 1f)

    Box(
        modifier = modifier
            .background(BackgroundCard, RoundedCornerShape(4.dp))
            .drawBehind {
                val centerY = size.height / 2
                val barHeight = size.height * 0.5f * kotlin.math.abs(normalizedValue)
                val barY = if (normalizedValue >= 0) {
                    centerY - barHeight
                } else {
                    centerY
                }

                val color = when {
                    normalizedValue > 0.7f -> NeonOrange
                    normalizedValue > 0.3f -> NeonGreen
                    normalizedValue > 0 -> PrimaryGreen
                    normalizedValue < -0.3f -> PrimaryYellow
                    else -> PrimaryBlue
                }

                drawRect(
                    color = color,
                    topLeft = Offset(size.width * 0.2f, barY),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.6f, barHeight)
                )

                // Center line
                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 2f
                )
            }
    )
}

@Composable
private fun SteeringBar(
    value: Float,
    modifier: Modifier = Modifier
) {
    val normalizedValue = value.coerceIn(-1f, 1f)

    Box(
        modifier = modifier
            .height(24.dp)
            .background(BackgroundCard, RoundedCornerShape(4.dp))
            .drawBehind {
                val centerX = size.width / 2
                val barWidth = size.width * 0.5f * kotlin.math.abs(normalizedValue)
                val barX = if (normalizedValue >= 0) {
                    centerX
                } else {
                    centerX - barWidth
                }

                val color = if (kotlin.math.abs(normalizedValue) > 0.7f) NeonOrange else NeonGreen

                drawRect(
                    color = color,
                    topLeft = Offset(barX, size.height * 0.2f),
                    size = androidx.compose.ui.geometry.Size(barWidth, size.height * 0.6f)
                )

                // Center line
                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, size.height),
                    strokeWidth = 2f
                )
            }
    )
}

@Composable
private fun StatusIndicator(
    label: String,
    active: Boolean,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(
                    if (active) color else color.copy(alpha = 0.2f),
                    RoundedCornerShape(2.dp)
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = if (active) color else TextSecondary
        )
    }
}

// Reference to VehicleState.Direction
private typealias VehicleState = com.robolig.control.domain.model.VehicleState
