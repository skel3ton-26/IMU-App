package com.example.dentalimumonitor.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dentalimumonitor.theme.*
import kotlin.math.min
import kotlin.math.sqrt

@Composable
fun MonitorScreen(
    viewModel: TelemetryViewModel,
    modifier: Modifier = Modifier
) {
    val sample by viewModel.telemetryManager.currentSample.collectAsState()
    val settings by viewModel.telemetryManager.settings.collectAsState()

    val deviation = sqrt(sample.deviationPitch * sample.deviationPitch + sample.deviationRoll * sample.deviationRoll)

    val alignmentColor = when {
        deviation <= settings.greenZoneLimit -> Color(0xFF76D76A) // Lime green from screenshot
        deviation <= settings.redEventLimit -> WarningOrange
        else -> AlertRed
    }

    val animatedColor by animateColorAsState(
        targetValue = alignmentColor,
        animationSpec = tween(durationMillis = 300),
        label = "alignmentColor"
    )

    // Animated bubble position with spring physics
    val animatedDevPitch by animateFloatAsState(
        targetValue = sample.deviationPitch,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 200f),
        label = "monPitch"
    )
    val animatedDevRoll by animateFloatAsState(
        targetValue = sample.deviationRoll,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 200f),
        label = "monRoll"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(0.1f))

        // Target canvas
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f)
        ) {
            MonitorTargetCanvas(
                deviationPitch = animatedDevPitch,
                deviationRoll = animatedDevRoll,
                greenLimit = settings.greenZoneLimit,
                redLimit = settings.redEventLimit,
                alignmentColor = animatedColor,
                modifier = Modifier.size(280.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Title
        Text(
            text = "ALIGNMENT TARGET",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Pitch & Roll Deviation cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DeviationCard(
                label = "PITCH",
                value = sample.deviationPitch,
                modifier = Modifier.weight(1f)
            )
            DeviationCard(
                label = "ROLL",
                value = sample.deviationRoll,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.weight(0.15f))

        // Bottom action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.navigateToScreen(AppScreen.CALIBRATION) },
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, DentalGreen),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = DentalGreen,
                    containerColor = Color.Transparent
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Recalibrate",
                    modifier = Modifier.size(16.dp),
                    tint = DentalGreen
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Recalibrate", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DentalGreen)
            }

            Button(
                onClick = { viewModel.endSession() },
                colors = ButtonDefaults.buttonColors(containerColor = DentalGreen),
                shape = CircleShape,
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 8.dp
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "End",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("End Session", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun MonitorTargetCanvas(
    deviationPitch: Float,
    deviationRoll: Float,
    greenLimit: Float,
    redLimit: Float,
    alignmentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val center = Offset(width / 2, height / 2)
        val maxRadius = min(width, height) / 2
        val maxDisplayRange = 6.0f

        val strokeWidth = 1.dp.toPx()

        // 4 Concentric circles
        val spacing = maxRadius / 4
        for (i in 1..4) {
            drawCircle(
                color = LightCardBorder.copy(alpha = 0.4f),
                radius = spacing * i,
                center = center,
                style = Stroke(width = strokeWidth)
            )
        }

        // Crosshairs
        drawLine(
            color = LightCardBorder.copy(alpha = 0.4f),
            start = Offset(center.x - maxRadius, center.y),
            end = Offset(center.x + maxRadius, center.y),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = LightCardBorder.copy(alpha = 0.4f),
            start = Offset(center.x, center.y - maxRadius),
            end = Offset(center.x, center.y + maxRadius),
            strokeWidth = strokeWidth
        )

        // Bubble position
        val devX = (deviationRoll / maxDisplayRange).coerceIn(-1.0f, 1.0f)
        val devY = (deviationPitch / maxDisplayRange).coerceIn(-1.0f, 1.0f)
        val bubbleX = center.x + devX * (maxRadius - 16.dp.toPx())
        val bubbleY = center.y - devY * (maxRadius - 16.dp.toPx())

        // Bubble glow
        drawCircle(
            color = alignmentColor.copy(alpha = 0.18f),
            radius = 24.dp.toPx(),
            center = Offset(bubbleX, bubbleY)
        )

        // Bubble fill
        drawCircle(
            color = alignmentColor,
            radius = 16.dp.toPx(),
            center = Offset(bubbleX, bubbleY)
        )

        // White dot inside the bubble
        drawCircle(
            color = Color.White,
            radius = 4.dp.toPx(),
            center = Offset(bubbleX, bubbleY)
        )
    }
}

@Composable
fun DeviationCard(
    label: String,
    value: Float,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F6FA)),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.border(1.dp, LightCardBorder.copy(alpha = 0.5f), shape = RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = String.format("%.1f °", value),
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
