package com.example.dentalimumonitor.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dentalimumonitor.theme.*

@Composable
fun HistoryScreen(
    viewModel: TelemetryViewModel,
    modifier: Modifier = Modifier
) {
    val history by viewModel.reportsHistory.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Reports History",
            color = DentalGreen,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved session reports yet.\nStart a session on the Home screen.",
                    color = TextMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(history) { index, report ->
                    HistoryRow(
                        date = report.dateString,
                        duration = report.durationSeconds,
                        meanError = report.meanError,
                        redEvents = report.redEventsCount,
                        onRowClick = { viewModel.viewReport(report) }
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryRow(
    date: String,
    duration: Long,
    meanError: Float,
    redEvents: Int,
    onRowClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(14.dp), ambientColor = Color.Black.copy(alpha = 0.06f))
            .background(LightBackground, shape = RoundedCornerShape(14.dp))
            .border(1.dp, LightCardBorder, shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable { onRowClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = date,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Dur: ${formatDuration(duration)}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "Mean: ${String.format("%.2f°", meanError)}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "Red: $redEvents",
                    color = if (redEvents > 0) AlertRed else DentalGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Open",
            tint = TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
