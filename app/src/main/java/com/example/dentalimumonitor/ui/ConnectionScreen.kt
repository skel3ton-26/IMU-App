package com.example.dentalimumonitor.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalCellularAlt1Bar
import androidx.compose.material.icons.filled.SignalCellularAlt2Bar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import com.example.dentalimumonitor.data.ConnectionState
import com.example.dentalimumonitor.data.DiscoveredDevice
import com.example.dentalimumonitor.theme.*

@Composable
fun ConnectionScreen(
    viewModel: TelemetryViewModel,
    modifier: Modifier = Modifier
) {
    val connectionState by viewModel.telemetryManager.connectionState.collectAsState()
    val devices by viewModel.telemetryManager.discoveredDevices.collectAsState()
    val settings by viewModel.telemetryManager.settings.collectAsState()
    
    val context = LocalContext.current
    
    val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

    val bluetoothManager = remember { context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager }
    val bluetoothAdapter = remember { bluetoothManager?.adapter }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.telemetryManager.startDeviceScan()
        } else {
            Toast.makeText(context, "Bluetooth must be enabled to scan for devices.", Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionsMap ->
        val allGranted = permissionsMap.values.all { it }
        if (allGranted) {
            if (bluetoothAdapter?.isEnabled == true) {
                viewModel.telemetryManager.startDeviceScan()
            } else {
                try {
                    enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                } catch (e: Exception) {
                    Toast.makeText(context, "Please turn on Bluetooth to scan.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(
                context,
                "Bluetooth and Location permissions are required to scan for real devices.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun hasPermissions(context: Context, permissions: Array<String>): Boolean {
        return permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App header
        Text(
            text = "Dental Telemetry",
            color = DentalGreen,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.Start)
                .padding(bottom = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Bluetooth Pulse Graphic
        BluetoothPulseIndicator(
            isScanning = connectionState == ConnectionState.SCANNING,
            isConnected = connectionState == ConnectionState.CONNECTED
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Dental IMU Monitor",
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Pair your clinical handpiece to begin live telemetry data stream.",
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Scan button
        Button(
            onClick = {
                if (connectionState == ConnectionState.SCANNING) {
                    viewModel.telemetryManager.stopDeviceScan()
                } else {
                    if (settings.isDemoMode) {
                        viewModel.telemetryManager.startDeviceScan()
                    } else {
                        if (hasPermissions(context, requiredPermissions)) {
                            if (bluetoothAdapter?.isEnabled == true) {
                                viewModel.telemetryManager.startDeviceScan()
                            } else {
                                try {
                                    enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Please turn on Bluetooth to scan.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            permissionLauncher.launch(requiredPermissions)
                        }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (connectionState == ConnectionState.SCANNING) AlertRed else DentalGreen
            ),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp,
                pressedElevation = 8.dp
            )
        ) {
            Icon(
                imageVector = if (connectionState == ConnectionState.SCANNING)
                    Icons.AutoMirrored.Filled.BluetoothSearching else Icons.Default.Bluetooth,
                contentDescription = "Bluetooth",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (connectionState == ConnectionState.SCANNING) "Stop Scan" else "Scan for Devices",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Discovered devices list header
        Text(
            text = "DISCOVERED DEVICES",
            color = TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier
                .align(Alignment.Start)
                .padding(bottom = 10.dp)
        )

        // Device list
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (devices.isEmpty() && connectionState != ConnectionState.SCANNING) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No devices found. Tap Scan to search.",
                            color = TextMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (devices.isEmpty() && connectionState == ConnectionState.SCANNING) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = DentalGreen,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Searching for nearby devices…",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(devices) { index, device ->
                    AnimatedVisibility(
                        visible = true,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = tween(
                                durationMillis = 350,
                                delayMillis = index * 80,
                                easing = FastOutSlowInEasing
                            )
                        ) + fadeIn(
                            animationSpec = tween(
                                durationMillis = 350,
                                delayMillis = index * 80
                            )
                        )
                    ) {
                        DeviceRow(
                            device = device,
                            isConnecting = connectionState == ConnectionState.CONNECTING,
                            onConnectClick = {
                                viewModel.handleConnectClick(device.address, device.name)
                                viewModel.navigateToScreen(AppScreen.CALIBRATION)
                            }
                        )
                    }
                }
            }
        }

        // Permissions warning footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Info",
                tint = TextMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "CHECK PERMISSIONS: BLUETOOTH, LOCATION",
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun BluetoothPulseIndicator(
    isScanning: Boolean,
    isConnected: Boolean
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale1 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse1"
    )
    val alpha1 by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha1"
    )
    val scale2 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(1000)
        ),
        label = "pulse2"
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(1000)
        ),
        label = "pulseAlpha2"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(150.dp)
    ) {
        // Pulsing rings
        if (isScanning) {
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .graphicsLayer {
                        scaleX = scale1
                        scaleY = scale1
                        alpha = alpha1
                    }
                    .background(DentalGreenGlow, shape = CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .graphicsLayer {
                        scaleX = scale2
                        scaleY = scale2
                        alpha = alpha2
                    }
                    .background(DentalGreenGlow, shape = CircleShape)
            )
        }

        // Center circle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .shadow(
                    elevation = if (isConnected) 8.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = if (isConnected) DentalGreen.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.1f),
                    spotColor = if (isConnected) DentalGreen.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.1f)
                )
                .background(
                    color = if (isConnected) DentalGreenSurface else LightSurfaceCard,
                    shape = CircleShape
                )
                .border(
                    width = 2.dp,
                    color = if (isConnected) DentalGreen else LightCardBorder,
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = Icons.Default.Bluetooth,
                contentDescription = "Bluetooth icon",
                tint = if (isConnected) DentalGreen else TextSecondary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun DeviceRow(
    device: DiscoveredDevice,
    isConnecting: Boolean,
    onConnectClick: () -> Unit
) {
    val isEnabled = !isConnecting && device.isSupported

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color.Black.copy(alpha = 0.06f)
            )
            .background(LightBackground, shape = RoundedCornerShape(14.dp))
            .border(1.dp, LightCardBorder, shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = isEnabled) { onConnectClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Signal icon
        val signalIcon = when {
            device.rssi > -50 -> Icons.Default.SignalCellularAlt
            device.rssi > -70 -> Icons.Default.SignalCellularAlt2Bar
            else -> Icons.Default.SignalCellularAlt1Bar
        }
        Icon(
            imageVector = signalIcon,
            contentDescription = "Signal",
            tint = if (device.isSupported) DentalGreen else TextMuted,
            modifier = Modifier.size(22.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        // Text labels
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.name,
                color = if (device.isSupported) TextPrimary else TextSecondary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (device.isSupported) "READY TO PAIR" else "Not supported",
                color = if (device.isSupported) DentalGreen else TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }

        // RSSI value
        Text(
            text = "${device.rssi} dBm",
            color = TextMuted,
            fontSize = 12.sp
        )
    }
}
