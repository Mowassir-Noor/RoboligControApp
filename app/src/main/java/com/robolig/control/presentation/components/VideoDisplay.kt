package com.robolig.control.presentation.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robolig.control.presentation.theme.BackgroundDark
import com.robolig.control.presentation.theme.Crosshair
import com.robolig.control.presentation.theme.NeonCyan
import com.robolig.control.presentation.theme.NeonGreen
import com.robolig.control.presentation.theme.NeonRed
import com.robolig.control.presentation.theme.PrimaryCyan
import com.robolig.control.presentation.theme.PrimaryRed
import com.robolig.control.presentation.theme.TextPrimary
import com.robolig.control.presentation.theme.TextSecondary

@Composable
fun VideoDisplay(
    bitmap: Bitmap?,
    isStreaming: Boolean,
    fps: Int,
    bitrate: Int,
    error: String?,
    showOverlay: Boolean = true,
    showGrid: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(BackgroundDark, RoundedCornerShape(8.dp))
            .drawBehind {
                if (showGrid) {
                    // Draw tactical grid overlay
                    val gridColor = Crosshair.copy(alpha = 0.15f)
                    val strokeWidth = 1f

                    // Horizontal lines
                    repeat(5) { i ->
                        val y = size.height * (i + 1) / 6f
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokeWidth
                        )
                    }

                    // Vertical lines
                    repeat(5) { i ->
                        val x = size.width * (i + 1) / 6f
                        drawLine(
                            color = gridColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = strokeWidth
                        )
                    }

                    // Center crosshair
                    val centerX = size.width / 2
                    val centerY = size.height / 2
                    val crosshairLength = 20f
                    val crosshairColor = Crosshair

                    // Horizontal crosshair
                    drawLine(
                        color = crosshairColor,
                        start = Offset(centerX - crosshairLength, centerY),
                        end = Offset(centerX + crosshairLength, centerY),
                        strokeWidth = 2f
                    )

                    // Vertical crosshair
                    drawLine(
                        color = crosshairColor,
                        start = Offset(centerX, centerY - crosshairLength),
                        end = Offset(centerX, centerY + crosshairLength),
                        strokeWidth = 2f
                    )

                    // Corner brackets
                    val bracketLength = 40f
                    val bracketOffset = 20f

                    // Top-left
                    drawLine(
                        color = crosshairColor,
                        start = Offset(bracketOffset, bracketOffset),
                        end = Offset(bracketOffset + bracketLength, bracketOffset),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = crosshairColor,
                        start = Offset(bracketOffset, bracketOffset),
                        end = Offset(bracketOffset, bracketOffset + bracketLength),
                        strokeWidth = 2f
                    )

                    // Top-right
                    drawLine(
                        color = crosshairColor,
                        start = Offset(size.width - bracketOffset - bracketLength, bracketOffset),
                        end = Offset(size.width - bracketOffset, bracketOffset),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = crosshairColor,
                        start = Offset(size.width - bracketOffset, bracketOffset),
                        end = Offset(size.width - bracketOffset, bracketOffset + bracketLength),
                        strokeWidth = 2f
                    )

                    // Bottom-left
                    drawLine(
                        color = crosshairColor,
                        start = Offset(bracketOffset, size.height - bracketOffset),
                        end = Offset(bracketOffset + bracketLength, size.height - bracketOffset),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = crosshairColor,
                        start = Offset(bracketOffset, size.height - bracketOffset - bracketLength),
                        end = Offset(bracketOffset, size.height - bracketOffset),
                        strokeWidth = 2f
                    )

                    // Bottom-right
                    drawLine(
                        color = crosshairColor,
                        start = Offset(size.width - bracketOffset - bracketLength, size.height - bracketOffset),
                        end = Offset(size.width - bracketOffset, size.height - bracketOffset),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = crosshairColor,
                        start = Offset(size.width - bracketOffset, size.height - bracketOffset - bracketLength),
                        end = Offset(size.width - bracketOffset, size.height - bracketOffset),
                        strokeWidth = 2f
                    )
                }
            }
    ) {
        // Video frame
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Camera feed",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        // Loading / error state
        AnimatedVisibility(
            visible = !isStreaming || error != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                if (error != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NO SIGNAL",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryRed
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    CircularProgressIndicator(
                        color = PrimaryCyan,
                        modifier = Modifier.size(48.dp),
                        strokeWidth = 3.dp
                    )
                }
            }
        }

        // Overlay info
        if (showOverlay && isStreaming) {
            // Top-left: FPS and bitrate
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .background(
                        Color.Black.copy(alpha = 0.5f),
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    // Recording indicator
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(NeonRed, RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = NeonRed
                        )
                    )
                    Text(
                        text = "${fps}FPS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = NeonGreen
                        )
                    )
                    Text(
                        text = "${bitrate}kbps",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = NeonCyan
                        )
                    )
                }
            }

            // Top-right: Timestamp
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(
                        Color.Black.copy(alpha = 0.5f),
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val timestamp = remember {
                    java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US)
                        .format(java.util.Date())
                }
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                )
            }
        }
    }
}

@Composable
fun MiniVideoDisplay(
    bitmap: Bitmap?,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(BackgroundDark, RoundedCornerShape(6.dp))
    ) {
        if (bitmap != null && isStreaming) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Camera feed",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = PrimaryCyan,
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            }
        }

        // Live indicator
        if (isStreaming) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(6.dp)
                    .background(NeonRed, CircleShape)
            )
        }
    }
}
