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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Hand
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.robolig.control.data.repository.ArmPreset
import com.robolig.control.presentation.components.EmergencyStopButton
import com.robolig.control.presentation.components.ServoGauge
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
import com.robolig.control.presentation.theme.PrimaryPurple
import com.robolig.control.presentation.theme.PrimaryYellow
import com.robolig.control.presentation.theme.TextPrimary
import com.robolig.control.presentation.theme.TextSecondary
import com.robolig.control.presentation.viewmodel.MainUiState
import com.robolig.control.presentation.viewmodel.MainViewModel

@Composable
fun ArmControlPage(
    viewModel: MainViewModel,
    uiState: MainUiState
) {
    var precisionMode by remember { mutableStateOf(false) }
    var armLocked by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left sidebar - PTZ and Arm Joystick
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
                        text = "ROBOTIC ARM",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = PrimaryOrange
                        )
                    )
                    Text(
                        text = "ARM + PTZ CONTROL",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = TextPrimary
                    )
                }
            }

            // PTZ Joystick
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
                        text = "PTZ CAMERA",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    TacticalJoystick(
                        size = 130.dp,
                        maxRange = 40.dp,
                        deadzone = 0.05f,
                        color = PrimaryBlue,
                        onPositionChange = { x, y ->
                            viewModel.updatePTZControl(
                                pan = x,
                                tilt = -y
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // PTZ Quick Actions
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PTZActionButton(
                            icon = Icons.Default.CenterFocusStrong,
                            label = "CENTER",
                            onClick = { viewModel.centerPTZ() }
                        )
                        PTZActionButton(
                            icon = Icons.Default.ZoomIn,
                            label = "ZOOM",
                            onClick = { }
                        )
                    }
                }
            }

            // Arm Joystick (for base/shoulder quick control)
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
                        text = "ARM QUICK",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    TacticalJoystick(
                        size = 130.dp,
                        maxRange = 40.dp,
                        deadzone = 0.05f,
                        color = PrimaryOrange,
                        onPositionChange = { x, y ->
                            // Quick arm control - adjust base and shoulder
                            if (!armLocked) {
                                val current = uiState.armState
                                viewModel.updateArmControl(
                                    baseRotation = (current.baseRotation + x * 5).coerceIn(0f, 180f),
                                    shoulder = (current.shoulderAngle - y * 5).coerceIn(0f, 180f)
                                )
                            }
                        }
                    )
                }
            }

            // Mode toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeToggleButton(
                    active = precisionMode,
                    onToggle = {
                        precisionMode = !precisionMode
                        viewModel.setArmPrecisionMode(precisionMode)
                    },
                    icon = Icons.Default.PrecisionManufacturing,
                    label = "PRECISION",
                    color = PrimaryCyan,
                    modifier = Modifier.weight(1f)
                )

                ModeToggleButton(
                    active = armLocked,
                    onToggle = {
                        armLocked = !armLocked
                        viewModel.setArmLock(armLocked)
                    },
                    icon = if (armLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    label = if (armLocked) "LOCKED" else "UNLOCK",
                    color = if (armLocked) NeonRed else PrimaryGreen,
                    modifier = Modifier.weight(1f)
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

        // Right sidebar - Servo Sliders and Presets
        Column(
            modifier = Modifier
                .width(200.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Servo Controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.5f)
                    .background(BackgroundGlass, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "SERVO CONTROLS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Servo sliders
                    ServoSliderRow(
                        label = "BASE",
                        value = uiState.armState.baseRotation,
                        onValueChange = { viewModel.updateArmControl(baseRotation = it) },
                        enabled = !armLocked
                    )

                    ServoSliderRow(
                        label = "SHOULDER",
                        value = uiState.armState.shoulderAngle,
                        onValueChange = { viewModel.updateArmControl(shoulder = it) },
                        enabled = !armLocked
                    )

                    ServoSliderRow(
                        label = "ELBOW",
                        value = uiState.armState.elbowAngle,
                        onValueChange = { viewModel.updateArmControl(elbow = it) },
                        enabled = !armLocked
                    )

                    ServoSliderRow(
                        label = "WRIST PITCH",
                        value = uiState.armState.wristPitch,
                        onValueChange = { viewModel.updateArmControl(wristPitch = it) },
                        enabled = !armLocked
                    )

                    ServoSliderRow(
                        label = "WRIST ROLL",
                        value = uiState.armState.wristRoll,
                        onValueChange = { viewModel.updateArmControl(wristRoll = it) },
                        enabled = !armLocked
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Gripper control
                    Text(
                        text = "GRIPPER",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GripperButton(
                            label = "CLOSE",
                            onPress = {
                                viewModel.updateArmControl(gripper = 0f)
                            },
                            modifier = Modifier.weight(1f)
                        )

                        GripperButton(
                            label = "OPEN",
                            onPress = {
                                viewModel.updateArmControl(gripper = 100f)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Current gripper value
                    LinearGauge(
                        value = uiState.armState.gripperOpening / 100f,
                        label = "OPENING",
                        color = PrimaryGreen
                    )
                }
            }

            // Arm telemetry gauges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(BackgroundGlass, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "ARM STATUS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ServoGauge(
                            label = "BASE",
                            value = uiState.armState.baseRotation.toInt(),
                            modifier = Modifier.weight(1f)
                        )
                        ServoGauge(
                            label = "SHLDR",
                            value = uiState.armState.shoulderAngle.toInt(),
                            modifier = Modifier.weight(1f)
                        )
                        ServoGauge(
                            label = "ELBOW",
                            value = uiState.armState.elbowAngle.toInt(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Preset buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundGlass, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "PRESETS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = TextSecondary
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetButton(
                            label = "HOME",
                            color = PrimaryCyan,
                            onClick = { viewModel.applyArmPreset(ArmPreset.HOME) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetButton(
                            label = "PICK",
                            color = PrimaryYellow,
                            onClick = { viewModel.applyArmPreset(ArmPreset.PICK) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetButton(
                            label = "PLACE",
                            color = PrimaryGreen,
                            onClick = { viewModel.applyArmPreset(ArmPreset.PLACE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PTZActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(BackgroundCard, RoundedCornerShape(6.dp))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onClick() })
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PrimaryBlue,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 8.sp),
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ModeToggleButton(
    active: Boolean,
    onToggle: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .background(
                brush = if (active)
                    Brush.verticalGradient(listOf(color, color.copy(alpha = 0.6f)))
                else
                    Brush.verticalGradient(listOf(color.copy(alpha = 0.3f), color.copy(alpha = 0.1f))),
                shape = RoundedCornerShape(8.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onToggle() })
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.White else color,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White else color
                )
            )
        }
    }
}

@Composable
private fun ServoSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    enabled: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
            color = if (enabled) TextSecondary else TextSecondary.copy(alpha = 0.5f),
            modifier = Modifier.width(60.dp)
        )

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..180f,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = PrimaryOrange,
                activeTrackColor = PrimaryOrange,
                inactiveTrackColor = BackgroundCard,
                disabledThumbColor = TextSecondary.copy(alpha = 0.3f),
                disabledActiveTrackColor = TextSecondary.copy(alpha = 0.3f)
            )
        )

        Text(
            text = "${value.toInt()}°",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (enabled) PrimaryOrange else TextSecondary.copy(alpha = 0.5f),
            modifier = Modifier.width(30.dp)
        )
    }
}

@Composable
private fun GripperButton(
    label: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .background(
                brush = Brush.verticalGradient(
                    listOf(PrimaryGreen.copy(alpha = 0.6f), PrimaryGreen.copy(alpha = 0.3f))
                ),
                shape = RoundedCornerShape(6.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onPress() })
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
    }
}

@Composable
private fun LinearGauge(
    value: Float,
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
            color = TextSecondary,
            modifier = Modifier.width(50.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .background(BackgroundCard, RoundedCornerShape(4.dp))
                .drawBehind {
                    drawRect(
                        color = color,
                        topLeft = Offset(0f, 0f),
                        size = androidx.compose.ui.geometry.Size(size.width * value.coerceIn(0f, 1f), size.height)
                    )
                }
        )

        Text(
            text = "${(value * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color,
            modifier = Modifier.width(35.dp)
        )
    }
}

@Composable
private fun PresetButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .background(
                brush = Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.5f), color.copy(alpha = 0.2f))
                ),
                shape = RoundedCornerShape(6.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        )
    }
}
