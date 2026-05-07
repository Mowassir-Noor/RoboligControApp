package com.robolig.control.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.robolig.control.presentation.components.ConnectionStatusBar
import com.robolig.control.presentation.components.EmergencyStopButton
import com.robolig.control.presentation.components.TelemetryPanel
import com.robolig.control.presentation.components.VideoDisplay
import com.robolig.control.presentation.theme.BackgroundDark
import com.robolig.control.presentation.theme.BackgroundGlass
import com.robolig.control.presentation.theme.BackgroundPanel
import com.robolig.control.presentation.theme.NeonRed
import com.robolig.control.presentation.theme.PrimaryCyan
import com.robolig.control.presentation.theme.PrimaryGreen
import com.robolig.control.presentation.theme.PrimaryOrange
import com.robolig.control.presentation.theme.TextPrimary
import com.robolig.control.presentation.theme.TextSecondary
import com.robolig.control.presentation.viewmodel.MainUiState
import com.robolig.control.presentation.viewmodel.MainViewModel

@Composable
fun MainControlScreen(
    viewModel: MainViewModel,
    uiState: MainUiState
) {
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }

    Row(modifier = Modifier.fillMaxSize()) {
        // Navigation Rail
        NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = BackgroundPanel,
            contentColor = TextPrimary
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // App title
            Text(
                text = "ROBOLIG",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    color = PrimaryCyan
                ),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Vehicle Control Tab
            NavigationRailItem(
                icon = {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = "Vehicle"
                    )
                },
                label = {
                    Text(
                        "VEHICLE",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp)
                    )
                },
                selected = selectedPage == 0,
                onClick = { selectedPage = 0 },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = PrimaryGreen,
                    selectedTextColor = PrimaryGreen,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = PrimaryGreen.copy(alpha = 0.2f)
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Arm + PTZ Control Tab
            NavigationRailItem(
                icon = {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = "Arm"
                    )
                },
                label = {
                    Text(
                        "ARM+PTZ",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp)
                    )
                },
                selected = selectedPage == 1,
                onClick = { selectedPage = 1 },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = PrimaryOrange,
                    selectedTextColor = PrimaryOrange,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = PrimaryOrange.copy(alpha = 0.2f)
                )
            )

            Spacer(modifier = Modifier.weight(1f))

            // Status summary at bottom of rail
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ConnectionStatusBar(
                    isConnected = uiState.isConnected,
                    isConnecting = uiState.isConnecting,
                    error = uiState.connectionError
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Main content area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(8.dp)
        ) {
            AnimatedContent(
                targetState = selectedPage,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(
                        animationSpec = tween(300),
                        initialOffsetX = { it * direction }
                    ) + fadeIn()) togetherWith
                    (slideOutHorizontally(
                        animationSpec = tween(300),
                        targetOffsetX = { it * -direction }
                    ) + fadeOut())
                },
                label = "page_transition"
            ) { page ->
                when (page) {
                    0 -> VehicleControlPage(
                        viewModel = viewModel,
                        uiState = uiState
                    )
                    1 -> ArmControlPage(
                        viewModel = viewModel,
                        uiState = uiState
                    )
                }
            }

            // Emergency stop overlay - always visible
            if (uiState.isEmergencyActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NeonRed.copy(alpha = 0.3f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        EmergencyStopButton(
                            isActive = true,
                            onClick = { viewModel.resetEmergencyStop() }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "TAP TO RESET",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersistentVideoPanel(
    uiState: MainUiState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        VideoDisplay(
            bitmap = uiState.videoBitmap,
            isStreaming = uiState.isVideoStreaming,
            fps = uiState.videoFps,
            bitrate = uiState.videoBitrate,
            error = uiState.videoError,
            showOverlay = true,
            showGrid = true,
            modifier = Modifier.fillMaxSize()
        )

        // Telemetry overlay
        TelemetryPanel(
            telemetry = uiState.telemetryData,
            fps = uiState.videoFps,
            bitrate = uiState.videoBitrate,
            latency = uiState.telemetryData?.let {
                (System.currentTimeMillis() - it.timestamp).toInt()
            } ?: 0,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .width(140.dp)
        )
    }
}
