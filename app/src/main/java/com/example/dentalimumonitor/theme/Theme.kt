package com.example.dentalimumonitor.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AppColorScheme = lightColorScheme(
    primary = DentalGreen,
    secondary = BluetoothBlue,
    tertiary = WarningOrange,
    background = LightBackground,
    surface = LightSurface,
    onPrimary = TextOnGreen,
    onSecondary = TextOnGreen,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = LightSurfaceCard,
    outline = LightCardBorder,
    surfaceContainer = LightNavBar
)

@Composable
fun DentalIMUMonitorTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = Typography,
        content = content
    )
}
