package com.example.dentalimumonitor.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dentalimumonitor.theme.*
import kotlin.math.min

@Composable
fun CalibrationScreen(
    viewModel: TelemetryViewModel,
    modifier: Modifier = Modifier
) {
    val sample by viewModel.telemetryManager.currentSample.collectAsState()

    // Animate bubble position smoothly
    val animatedPitch by animateFloatAsState(
        targetValue = sample.rawPitch,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "calPitch"
    )
    val animatedRoll by animateFloatAsState(
        targetValue = sample.rawRoll,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "calRoll"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Connected Badge
        Row(
            modifier = Modifier
                .align(Alignment.Start)
                .background(DentalGreenSurface, shape = RoundedCornerShape(20.dp))
                .border(1.dp, DentalGreen.copy(alpha = 0.3f), shape = RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(DentalGreen, shape = CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "DENTALIMU",
                color = DentalGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Title and description
        Text(
            text = "Zero-Reference Setup",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Hold handpiece at the target working angle, wait for readings to stabilize, then set the home position.",
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Large Calibration Target Visual
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f)
        ) {
            CalibrationBubbleTarget(
                pitch = animatedPitch,
                roll = animatedRoll,
                modifier = Modifier.size(260.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // SET HOME button
        Button(
            onClick = { viewModel.handleSetHomeClick() },
            colors = ButtonDefaults.buttonColors(containerColor = DentalGreen),
            shape = RoundedCornerShape(28.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "SET HOME POSITION",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 0.5.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Cancel button
        OutlinedButton(
            onClick = { viewModel.handleCancelCalibrationClick() },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = "Cancel",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun CalibrationBubbleTarget(
    pitch: Float,
    roll: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val center = Offset(width / 2, height / 2)
        val maxDisplayRange = 15.0f
        val maxRadius = min(width, height) / 2

        val strokeWidth = 1.dp.toPx()

        // Outer Ring
        drawCircle(
            color = LightCardBorder,
            radius = maxRadius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Middle ring
        drawCircle(
            color = LightCardBorder.copy(alpha = 0.6f),
            radius = maxRadius * 0.66f,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Inner green zone ring
        drawCircle(
            color = DentalGreen.copy(alpha = 0.25f),
            radius = maxRadius * 0.33f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Center fill
        drawCircle(
            color = DentalGreen.copy(alpha = 0.05f),
            radius = maxRadius * 0.15f,
            center = center
        )

        // Crosshairs
        drawLine(
            color = LightCardBorder,
            start = Offset(center.x - maxRadius, center.y),
            end = Offset(center.x + maxRadius, center.y),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = LightCardBorder,
            start = Offset(center.x, center.y - maxRadius),
            end = Offset(center.x, center.y + maxRadius),
            strokeWidth = strokeWidth
        )

        // Bubble position
        val rollNormalized = (roll / maxDisplayRange).coerceIn(-1.0f, 1.0f)
        val pitchNormalized = (pitch / maxDisplayRange).coerceIn(-1.0f, 1.0f)
        val bubbleX = center.x + rollNormalized * (maxRadius - 14.dp.toPx())
        val bubbleY = center.y - pitchNormalized * (maxRadius - 14.dp.toPx())

        // Bubble glow
        drawCircle(
            color = DentalGreen.copy(alpha = 0.15f),
            radius = 24.dp.toPx(),
            center = Offset(bubbleX, bubbleY)
        )

        // Bubble
        drawCircle(
            color = DentalGreen,
            radius = 12.dp.toPx(),
            center = Offset(bubbleX, bubbleY)
        )
    }
}
