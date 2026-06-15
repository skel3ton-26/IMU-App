package com.example.dentalimumonitor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dentalimumonitor.data.TelemetrySettings
import com.example.dentalimumonitor.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: TelemetryViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.telemetryManager.settings.collectAsState()
    val scrollState = rememberScrollState()

    var greenLimit by remember(settings.greenZoneLimit) { mutableStateOf(settings.greenZoneLimit) }
    var redLimit by remember(settings.redEventLimit) { mutableStateOf(settings.redEventLimit) }
    var filterAlpha by remember(settings.filterAlpha) { mutableStateOf(settings.filterAlpha) }
    var isDemoMode by remember(settings.isDemoMode) { mutableStateOf(settings.isDemoMode) }
    var serviceUuid by remember(settings.bleServiceUuid) { mutableStateOf(settings.bleServiceUuid) }
    var charUuid by remember(settings.bleCharUuid) { mutableStateOf(settings.bleCharUuid) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightBackground)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Settings",
            color = DentalGreen,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Telemetry Input Mode
        Card(
            colors = CardDefaults.cardColors(containerColor = LightSurfaceCard),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LightCardBorder, shape = RoundedCornerShape(16.dp))
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "TELEMETRY INPUT MODE",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Interactive Demo Mode", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Generates simulated drift and vibration", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = isDemoMode,
                        onCheckedChange = {
                            isDemoMode = it
                            saveSettings(viewModel, greenLimit, redLimit, filterAlpha, it, serviceUuid, charUuid)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DentalGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = LightCardBorder
                        )
                    )
                }
            }
        }

        // Alignment Thresholds
        Card(
            colors = CardDefaults.cardColors(containerColor = LightSurfaceCard),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LightCardBorder, shape = RoundedCornerShape(16.dp))
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ALIGNMENT THRESHOLDS",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Green Zone Bound", color = TextPrimary, fontSize = 14.sp)
                    Text(
                        text = String.format("±%.1f°", greenLimit),
                        color = DentalGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = greenLimit,
                    onValueChange = {
                        greenLimit = it
                        if (greenLimit >= redLimit) redLimit = greenLimit + 0.5f
                        saveSettings(viewModel, greenLimit, redLimit, filterAlpha, isDemoMode, serviceUuid, charUuid)
                    },
                    valueRange = 0.5f..5.0f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = DentalGreen,
                        thumbColor = DentalGreen,
                        inactiveTrackColor = LightCardBorder
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Red Alarm Bound", color = TextPrimary, fontSize = 14.sp)
                    Text(
                        text = String.format("±%.1f°", redLimit),
                        color = AlertRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = redLimit,
                    onValueChange = {
                        redLimit = it
                        if (redLimit <= greenLimit) greenLimit = (redLimit - 0.5f).coerceAtLeast(0.5f)
                        saveSettings(viewModel, greenLimit, redLimit, filterAlpha, isDemoMode, serviceUuid, charUuid)
                    },
                    valueRange = 2.0f..10.0f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = AlertRed,
                        thumbColor = AlertRed,
                        inactiveTrackColor = LightCardBorder
                    )
                )
            }
        }

        // DSP Filter
        Card(
            colors = CardDefaults.cardColors(containerColor = LightSurfaceCard),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LightCardBorder, shape = RoundedCornerShape(16.dp))
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "DIGITAL SIGNAL PROCESSING (EMA)",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Filter Alpha Coefficient", color = TextPrimary, fontSize = 14.sp)
                    Text(
                        text = String.format("%.2f", filterAlpha),
                        color = BluetoothBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Lower values yield smoother data but introduce minor lag.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 8.dp, top = 2.dp)
                )
                Slider(
                    value = filterAlpha,
                    onValueChange = {
                        filterAlpha = it
                        saveSettings(viewModel, greenLimit, redLimit, filterAlpha, isDemoMode, serviceUuid, charUuid)
                    },
                    valueRange = 0.01f..1.0f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = BluetoothBlue,
                        thumbColor = BluetoothBlue,
                        inactiveTrackColor = LightCardBorder
                    )
                )
            }
        }

        // BLE UUID Config
        Card(
            colors = CardDefaults.cardColors(containerColor = LightSurfaceCard),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LightCardBorder, shape = RoundedCornerShape(16.dp))
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "BLE PROFILE UUID CONFIG",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = serviceUuid,
                    onValueChange = {
                        serviceUuid = it
                        saveSettings(viewModel, greenLimit, redLimit, filterAlpha, isDemoMode, it, charUuid)
                    },
                    label = { Text("Service UUID", color = TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = DentalGreen,
                        unfocusedBorderColor = LightCardBorder,
                        cursorColor = DentalGreen
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = charUuid,
                    onValueChange = {
                        charUuid = it
                        saveSettings(viewModel, greenLimit, redLimit, filterAlpha, isDemoMode, serviceUuid, it)
                    },
                    label = { Text("Rx Characteristic UUID", color = TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = DentalGreen,
                        unfocusedBorderColor = LightCardBorder,
                        cursorColor = DentalGreen
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun saveSettings(
    viewModel: TelemetryViewModel,
    greenLimit: Float,
    redLimit: Float,
    filterAlpha: Float,
    isDemoMode: Boolean,
    serviceUuid: String,
    charUuid: String
) {
    val newSettings = TelemetrySettings(
        targetPitch = 0.0f,
        targetRoll = 0.0f,
        greenZoneLimit = greenLimit,
        redEventLimit = redLimit,
        filterAlpha = filterAlpha,
        isDemoMode = isDemoMode,
        bleServiceUuid = serviceUuid,
        bleCharUuid = charUuid
    )
    viewModel.telemetryManager.updateSettings(newSettings)
}
