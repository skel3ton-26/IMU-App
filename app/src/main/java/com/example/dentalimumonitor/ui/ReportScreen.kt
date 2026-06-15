package com.example.dentalimumonitor.ui

import kotlin.math.sqrt
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.content.ContentValues
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import com.example.dentalimumonitor.data.SessionReport
import com.example.dentalimumonitor.data.TelemetrySample
import com.example.dentalimumonitor.theme.*

@Composable
fun ReportScreen(
    viewModel: TelemetryViewModel,
    modifier: Modifier = Modifier
) {
    val report by viewModel.activeReport.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightBackground)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (report == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No active report loaded.", color = TextSecondary)
            }
            return@Column
        }

        val r = report!!

        // Date and Title
        Text(
            text = "Session Report - ${r.dateString}",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Duration and status row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "⏱",
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Duration: ${formatDuration(r.durationSeconds)}",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }

            // Session Complete badge
            Row(
                modifier = Modifier
                    .background(DentalGreenSurface, shape = RoundedCornerShape(16.dp))
                    .border(1.dp, DentalGreen.copy(alpha = 0.3f), shape = RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(DentalGreen, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Session Complete",
                    color = DentalGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // KPI Grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Mean Error",
                    value = String.format("%.2f°", r.meanError),
                    iconColor = DentalGreen,
                    iconSurface = DentalGreenSurface,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Max Error",
                    value = String.format("%.2f°", r.maxError),
                    iconColor = if (r.maxError > 4f) AlertRed else WarningOrange,
                    iconSurface = if (r.maxError > 4f) AlertRedSurface else WarningOrangeSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Green Zone",
                    value = String.format("%.1f%%", r.greenZonePercentage),
                    iconColor = DentalGreen,
                    iconSurface = DentalGreenSurface,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Red Events",
                    value = r.redEventsCount.toString(),
                    iconColor = if (r.redEventsCount > 0) AlertRed else DentalGreen,
                    iconSurface = if (r.redEventsCount > 0) AlertRedSurface else DentalGreenSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Chart header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pitch and Roll Deviation",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendIndicator(color = DentalGreen, label = "PITCH")
                LegendIndicator(color = BluetoothBlue, label = "ROLL")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chart
        Card(
            colors = CardDefaults.cardColors(containerColor = LightSurfaceCard),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .border(1.dp, LightCardBorder, shape = RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp)
        ) {
            SessionReportChart(
                samples = r.samples,
                duration = r.durationSeconds,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Export PDF
        OutlinedButton(
            onClick = { exportPdfReport(context, r) },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DentalGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.Description, contentDescription = "Export", modifier = Modifier.size(18.dp), tint = DentalGreen)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export PDF", fontWeight = FontWeight.SemiBold, color = DentalGreen)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // New Session
        OutlinedButton(
            onClick = { viewModel.handleNewSessionClick() },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "New", modifier = Modifier.size(18.dp), tint = TextSecondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("New Session", fontWeight = FontWeight.SemiBold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Done
        Button(
            onClick = { viewModel.navigateToScreen(AppScreen.CONNECT) },
            colors = ButtonDefaults.buttonColors(containerColor = DentalGreen),
            shape = RoundedCornerShape(28.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Done", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    iconColor: Color,
    iconSurface: Color = LightSurfaceCard,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = LightSurfaceCard),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, LightCardBorder, shape = RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(iconColor, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LegendIndicator(
    color: Color,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, shape = CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SessionReportChart(
    samples: List<TelemetrySample>,
    duration: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val paddingLeft = 40.dp.toPx()
        val paddingBottom = 24.dp.toPx()
        val chartWidth = width - paddingLeft
        val chartHeight = height - paddingBottom

        val gridLines = listOf(-5f, -2f, 0f, 2f, 5f)
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#9AA0A6")
            textSize = 9.dp.toPx()
            textAlign = android.graphics.Paint.Align.RIGHT
            isAntiAlias = true
        }

        for (gridVal in gridLines) {
            val ratio = (gridVal + 5f) / 10f
            val y = chartHeight - ratio * chartHeight

            drawLine(
                color = if (gridVal == 0f) LightCardBorder else LightCardBorder.copy(alpha = 0.5f),
                start = Offset(paddingLeft, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )

            if (gridVal == 2f || gridVal == -2f) {
                drawLine(
                    color = DentalGreen.copy(alpha = 0.15f),
                    start = Offset(paddingLeft, y),
                    end = Offset(width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                        floatArrayOf(10f, 10f), 0f
                    )
                )
            }

            drawContext.canvas.nativeCanvas.drawText(
                "${gridVal.toInt()}°",
                paddingLeft - 8.dp.toPx(),
                y + 3.dp.toPx(),
                textPaint
            )
        }

        val maxSamplesToDraw = 120
        val step = if (samples.size > maxSamplesToDraw) samples.size / maxSamplesToDraw else 1
        val pointsToDraw = samples.filterIndexed { index, _ -> index % step == 0 }

        if (pointsToDraw.isNotEmpty()) {
            val pitchPath = Path()
            val rollPath = Path()
            val redEventAlerts = mutableListOf<Offset>()

            pointsToDraw.forEachIndexed { i, sample ->
                val xRatio = i.toFloat() / (pointsToDraw.size - 1).coerceAtLeast(1)
                val x = paddingLeft + xRatio * chartWidth

                val pitchRatio = (sample.deviationPitch + 5f).coerceIn(0f, 10f) / 10f
                val pitchY = chartHeight - pitchRatio * chartHeight
                val rollRatio = (sample.deviationRoll + 5f).coerceIn(0f, 10f) / 10f
                val rollY = chartHeight - rollRatio * chartHeight

                if (i == 0) {
                    pitchPath.moveTo(x, pitchY)
                    rollPath.moveTo(x, rollY)
                } else {
                    pitchPath.lineTo(x, pitchY)
                    rollPath.lineTo(x, rollY)
                }

                val errorMagnitude = sqrt(sample.deviationPitch * sample.deviationPitch + sample.deviationRoll * sample.deviationRoll)
                if (errorMagnitude > 4.0f && i % 10 == 0) {
                    redEventAlerts.add(Offset(x, pitchY))
                }
            }

            drawPath(pitchPath, DentalGreen, style = Stroke(width = 2.dp.toPx()))
            drawPath(rollPath, BluetoothBlue, style = Stroke(width = 2.dp.toPx()))

            for (alertPoint in redEventAlerts) {
                drawCircle(AlertRed, radius = 5.dp.toPx(), center = alertPoint, style = Stroke(width = 1.dp.toPx()))
                drawCircle(AlertRed, radius = 2.dp.toPx(), center = alertPoint)
            }
        }

        val timePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#9AA0A6")
            textSize = 8.dp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }

        drawContext.canvas.nativeCanvas.drawText("0:00", paddingLeft, height - 4.dp.toPx(), timePaint)
        drawContext.canvas.nativeCanvas.drawText(formatDuration(duration), width - 20.dp.toPx(), height - 4.dp.toPx(), timePaint)
    }
}

fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}

fun exportPdfReport(context: Context, report: SessionReport) {
    val pdfDocument = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = pdfDocument.startPage(pageInfo)
    val canvas = page.canvas

    val paint = Paint()
    val textPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.BLACK
    }

    // Header
    textPaint.textSize = 22f
    textPaint.isFakeBoldText = true
    canvas.drawText("Dental IMU Monitor", 40f, 60f, textPaint)
    
    textPaint.textSize = 12f
    textPaint.isFakeBoldText = false
    textPaint.color = android.graphics.Color.DKGRAY
    canvas.drawText("Clinical Session Telemetry Report", 40f, 80f, textPaint)

    // Divider
    paint.color = android.graphics.Color.parseColor("#2E7D32") // Dental Green accent line
    paint.strokeWidth = 3f
    canvas.drawLine(40f, 95f, 555f, 95f, paint)

    // Info Section
    textPaint.color = android.graphics.Color.BLACK
    textPaint.textSize = 12f
    textPaint.isFakeBoldText = true
    canvas.drawText("Session Metadata", 40f, 130f, textPaint)

    textPaint.isFakeBoldText = false
    canvas.drawText("Date: ${report.dateString}", 40f, 155f, textPaint)
    
    val durationMin = report.durationSeconds / 60
    val durationSec = report.durationSeconds % 60
    canvas.drawText(String.format("Duration: %02d:%02d", durationMin, durationSec), 40f, 175f, textPaint)

    // Divider
    paint.color = android.graphics.Color.LTGRAY
    paint.strokeWidth = 1f
    canvas.drawLine(40f, 195f, 555f, 195f, paint)

    // Stats Section
    textPaint.textSize = 12f
    textPaint.isFakeBoldText = true
    canvas.drawText("Performance Metrics", 40f, 225f, textPaint)

    textPaint.isFakeBoldText = false
    canvas.drawText("Mean Alignment Error:", 40f, 255f, textPaint)
    textPaint.isFakeBoldText = true
    canvas.drawText(String.format("%.2f°", report.meanError), 220f, 255f, textPaint)

    textPaint.isFakeBoldText = false
    canvas.drawText("Max Alignment Error:", 40f, 280f, textPaint)
    textPaint.isFakeBoldText = true
    canvas.drawText(String.format("%.2f°", report.maxError), 220f, 280f, textPaint)

    textPaint.isFakeBoldText = false
    canvas.drawText("Green Zone Compliance:", 40f, 305f, textPaint)
    textPaint.isFakeBoldText = true
    canvas.drawText(String.format("%.1f%%", report.greenZonePercentage), 220f, 305f, textPaint)

    textPaint.isFakeBoldText = false
    canvas.drawText("Red Deviation Events:", 40f, 330f, textPaint)
    textPaint.isFakeBoldText = true
    canvas.drawText(report.redEventsCount.toString(), 220f, 330f, textPaint)

    // Divider
    canvas.drawLine(40f, 360f, 555f, 360f, paint)

    // Footer
    paint.color = android.graphics.Color.LTGRAY
    canvas.drawLine(40f, 780f, 555f, 780f, paint)
    
    textPaint.textSize = 10f
    textPaint.isFakeBoldText = false
    textPaint.color = android.graphics.Color.GRAY
    canvas.drawText("Dental IMU Monitor — Patient Safety & Tool Alignment System", 40f, 800f, textPaint)

    pdfDocument.finishPage(page)

    val fileName = "Dental_IMU_Report_${System.currentTimeMillis()}.pdf"
    var outputStream: OutputStream? = null

    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                outputStream = resolver.openOutputStream(uri)
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, fileName)
            outputStream = FileOutputStream(file)
        }

        if (outputStream != null) {
            pdfDocument.writeTo(outputStream)
            Toast.makeText(context, "PDF Report saved successfully to Downloads folder!", Toast.LENGTH_LONG).show()
        } else {
            throw Exception("Could not open output stream")
        }
    } catch (e: Exception) {
        // Ultimate fallback to app specific downloads folder
        try {
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
            val fallbackStream = FileOutputStream(file)
            pdfDocument.writeTo(fallbackStream)
            fallbackStream.close()
            Toast.makeText(context, "Saved to App Downloads folder: ${file.name}", Toast.LENGTH_LONG).show()
        } catch (ex: Exception) {
            Toast.makeText(context, "Failed to save PDF: ${ex.message}", Toast.LENGTH_LONG).show()
        }
    } finally {
        try {
            outputStream?.close()
        } catch (e: Exception) {}
        pdfDocument.close()
    }
}
