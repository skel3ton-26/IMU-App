package com.example.dentalimumonitor.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.sin
import kotlin.random.Random

enum class ConnectionState {
    DISCONNECTED, SCANNING, CONNECTING, CONNECTED
}

data class DiscoveredDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val isSupported: Boolean = true
)

@SuppressLint("MissingPermission")
class TelemetryManager(private val context: Context) {

    private val tag = "TelemetryManager"

    // Settings
    private val _settings = MutableStateFlow(TelemetrySettings())
    val settings: StateFlow<TelemetrySettings> = _settings.asStateFlow()

    // Connection State
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    // Discovered Devices list
    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    // Current Telemetry Sample
    private val _currentSample = MutableStateFlow(TelemetrySample(0L, 0f, 0f, 0f, 0f, 0f, 0f, false))
    val currentSample: StateFlow<TelemetrySample> = _currentSample.asStateFlow()

    // Session status
    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    // Calibration settings
    private var homePitch = 0f
    private var homeRoll = 0f

    // Current filter states
    private var lastFilteredPitch = 0f
    private var lastFilteredRoll = 0f

    // State control parameters
    var isDrillingSimulated = MutableStateFlow(false)
    var isFilteringEnabled = MutableStateFlow(true)

    // BLE variables
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
        bluetoothManager?.adapter
    }
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var simulationJob: Job? = null
    private var scanTimeoutJob: Job? = null
    private var simulatedScanJob: Job? = null
    private val sessionSamples = mutableListOf<TelemetrySample>()
    private var sessionStartTime = 0L

    // Track discovered device addresses for deduplication
    private val discoveredAddresses = mutableMapOf<String, DiscoveredDevice>()

    fun updateSettings(newSettings: TelemetrySettings) {
        _settings.value = newSettings
        if (newSettings.isDemoMode) {
            disconnect()
        }
    }

    // ── Real BLE Scanning ────────────────────────────────────────────

    private val bleScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val deviceName = device.name ?: "Unknown Device"
            val address = device.address ?: return
            val rssi = result.rssi

            // Determine if device is a supported IMU
            val isSupported = deviceName.contains("IMU", ignoreCase = true) ||
                    deviceName.contains("Dental", ignoreCase = true) ||
                    deviceName.contains("ESP", ignoreCase = true) ||
                    deviceName.contains("BLE", ignoreCase = true)

            val discoveredDevice = DiscoveredDevice(
                name = deviceName,
                address = address,
                rssi = rssi,
                isSupported = isSupported
            )

            // Deduplicate by MAC address, update RSSI if already seen
            discoveredAddresses[address] = discoveredDevice
            _discoveredDevices.value = discoveredAddresses.values
                .sortedByDescending { it.isSupported }
                .toList()
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(tag, "BLE scan failed with error code: $errorCode")
            _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

    fun startDeviceScan() {
        if (_connectionState.value == ConnectionState.SCANNING) return
        _connectionState.value = ConnectionState.SCANNING
        _discoveredDevices.value = emptyList()
        discoveredAddresses.clear()

        if (_settings.value.isDemoMode) {
            startSimulatedScan()
            return
        }

        try {
            bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
            if (bluetoothLeScanner != null && bluetoothAdapter?.isEnabled == true) {
                bluetoothLeScanner?.startScan(bleScanCallback)
                Log.d(tag, "BLE scan started")
            } else {
                Log.w(tag, "Bluetooth is not enabled or scanner not available")
                _connectionState.value = ConnectionState.DISCONNECTED
                return
            }
        } catch (e: Exception) {
            Log.e(tag, "Error starting BLE scan", e)
            _connectionState.value = ConnectionState.DISCONNECTED
            return
        }

        // Auto-stop scan after 10 seconds
        scanTimeoutJob?.cancel()
        scanTimeoutJob = scope.launch {
            delay(10_000)
            if (_connectionState.value == ConnectionState.SCANNING) {
                stopDeviceScan()
            }
        }
    }

    private fun startSimulatedScan() {
        simulatedScanJob?.cancel()
        simulatedScanJob = scope.launch {
            Log.d(tag, "Starting simulated BLE scan")
            
            // First device after 800ms
            delay(800)
            val dev1 = DiscoveredDevice("Dental IMU-01", "AA:BB:CC:DD:EE:01", -65, true)
            discoveredAddresses[dev1.address] = dev1
            _discoveredDevices.value = discoveredAddresses.values.toList().sortedByDescending { it.isSupported }
            
            // Second device after another 1200ms
            delay(1200)
            val dev2 = DiscoveredDevice("ESP32-Dental-Handpiece", "AA:BB:CC:DD:EE:02", -58, true)
            discoveredAddresses[dev2.address] = dev2
            _discoveredDevices.value = discoveredAddresses.values.toList().sortedByDescending { it.isSupported }
            
            // Third (unsupported) device after another 1000ms
            delay(1000)
            val dev3 = DiscoveredDevice("Room Bluetooth TV", "AA:BB:CC:DD:EE:03", -82, false)
            discoveredAddresses[dev3.address] = dev3
            _discoveredDevices.value = discoveredAddresses.values.toList().sortedByDescending { it.isSupported }

            // Wait until 10 seconds total to auto-stop
            delay(7000)
            if (_connectionState.value == ConnectionState.SCANNING) {
                stopDeviceScan()
            }
        }
    }

    fun stopDeviceScan() {
        scanTimeoutJob?.cancel()
        simulatedScanJob?.cancel()
        simulatedScanJob = null
        if (!_settings.value.isDemoMode) {
            try {
                bluetoothLeScanner?.stopScan(bleScanCallback)
                Log.d(tag, "BLE scan stopped")
            } catch (e: Exception) {
                Log.e(tag, "Error stopping BLE scan", e)
            }
        }
        if (_connectionState.value == ConnectionState.SCANNING) {
            _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

    fun connect(deviceAddress: String, deviceName: String) {
        stopDeviceScan()
        _connectionState.value = ConnectionState.CONNECTING

        if (_settings.value.isDemoMode) {
            // Simulated connection transition
            scope.launch {
                delay(1500)
                _connectionState.value = ConnectionState.CONNECTED
                startTelemetrySimulation()
                Log.d(tag, "Demo device connected: $deviceName")
            }
        } else {
            // Real BLE connection
            val device = bluetoothAdapter?.getRemoteDevice(deviceAddress)
            if (device == null) {
                _connectionState.value = ConnectionState.DISCONNECTED
                return
            }
            scope.launch(Dispatchers.Main) {
                bluetoothGatt = device.connectGatt(context, false, gattCallback)
            }
        }
    }

    fun disconnect() {
        stopTelemetrySimulation()
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    fun calibrateHome() {
        val sample = _currentSample.value
        homePitch = sample.rawPitch
        homeRoll = sample.rawRoll
        Log.d(tag, "Calibrated home position: Pitch=$homePitch°, Roll=$homeRoll°")
    }

    fun resetCalibration() {
        homePitch = 0f
        homeRoll = 0f
    }

    fun startSession() {
        sessionSamples.clear()
        sessionStartTime = System.currentTimeMillis()
        _isSessionActive.value = true
        Log.d(tag, "Session started")
    }

    fun endSession(): SessionReport {
        _isSessionActive.value = false
        val duration = (System.currentTimeMillis() - sessionStartTime) / 1000L

        // Calculate statistics
        var totalError = 0f
        var maxError = 0f
        var greenZoneSamples = 0
        var inRedZone = false
        var redEvents = 0

        val limitGreen = _settings.value.greenZoneLimit
        val limitRed = _settings.value.redEventLimit

        for (sample in sessionSamples) {
            val totalDeviation = kotlin.math.sqrt(sample.deviationPitch * sample.deviationPitch + sample.deviationRoll * sample.deviationRoll)
            totalError += totalDeviation
            if (totalDeviation > maxError) {
                maxError = totalDeviation
            }
            if (totalDeviation <= limitGreen) {
                greenZoneSamples++
            }

            // Red events tracking: threshold transitions
            if (totalDeviation > limitRed) {
                if (!inRedZone) {
                    redEvents++
                    inRedZone = true
                }
            } else {
                inRedZone = false
            }
        }

        val meanError = if (sessionSamples.isNotEmpty()) totalError / sessionSamples.size else 0f
        val greenZonePct = if (sessionSamples.isNotEmpty()) (greenZoneSamples.toFloat() / sessionSamples.size) * 100f else 0f

        val report = SessionReport(
            id = UUID.randomUUID().toString(),
            dateString = java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date()),
            durationSeconds = duration,
            meanError = meanError,
            maxError = maxError,
            greenZonePercentage = greenZonePct,
            redEventsCount = redEvents,
            samples = ArrayList(sessionSamples)
        )

        Log.d(tag, "Session ended. Mean Error=$meanError°, Max Error=$maxError°, Red Events=$redEvents")
        return report
    }

    private fun startTelemetrySimulation() {
        simulationJob?.cancel()
        var time = 0f
        simulationJob = scope.launch {
            while (isActive) {
                delay(20) // 50 Hz

                // Base motion: simulated hand tremor / slow breathing movements
                time += 0.02f
                val slowDriftPitch = sin(time * 0.8f) * 1.5f + sin(time * 2.5f) * 0.3f
                val slowDriftRoll = sin(time * 0.6f + 1.0f) * 2.0f + sin(time * 3.1f) * 0.4f

                var finalRawPitch = slowDriftPitch
                var finalRawRoll = slowDriftRoll

                // Add simulated drilling vibrations
                val drilling = isDrillingSimulated.value
                if (drilling) {
                    val vibrationNoisePitch = (Random.nextFloat() - 0.5f) * 6.0f
                    val vibrationNoiseRoll = (Random.nextFloat() - 0.5f) * 6.0f
                    finalRawPitch += vibrationNoisePitch
                    finalRawRoll += vibrationNoiseRoll
                }

                // Apply DSP Low-Pass filter (EMA)
                val alpha = _settings.value.filterAlpha
                val filteredPitch: Float
                val filteredRoll: Float

                if (isFilteringEnabled.value) {
                    filteredPitch = alpha * finalRawPitch + (1f - alpha) * lastFilteredPitch
                    filteredRoll = alpha * finalRawRoll + (1f - alpha) * lastFilteredRoll
                } else {
                    filteredPitch = finalRawPitch
                    filteredRoll = finalRawRoll
                }

                lastFilteredPitch = filteredPitch
                lastFilteredRoll = filteredRoll

                // Deviation from calibrated home position
                val devPitch = filteredPitch - homePitch
                val devRoll = filteredRoll - homeRoll

                val sample = TelemetrySample(
                    timestampMs = System.currentTimeMillis() - (if (_isSessionActive.value) sessionStartTime else 0L),
                    rawPitch = finalRawPitch,
                    rawRoll = finalRawRoll,
                    filteredPitch = filteredPitch,
                    filteredRoll = filteredRoll,
                    deviationPitch = devPitch,
                    deviationRoll = devRoll,
                    isDrilling = drilling
                )

                _currentSample.value = sample

                if (_isSessionActive.value) {
                    sessionSamples.add(sample)
                }
            }
        }
    }

    private fun stopTelemetrySimulation() {
        simulationJob?.cancel()
        simulationJob = null
    }

    // BLE GATT Callbacks
    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(tag, "GATT connection failure: status=$status")
                disconnect()
                return
            }

            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d(tag, "Connected to GATT server. Discovering services...")
                _connectionState.value = ConnectionState.CONNECTED
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d(tag, "Disconnected from GATT server.")
                disconnect()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return

            val serviceUuid = UUID.fromString(_settings.value.bleServiceUuid)
            val charUuid = UUID.fromString(_settings.value.bleCharUuid)

            val service = gatt.getService(serviceUuid)
            val characteristic = service?.getCharacteristic(charUuid)

            if (characteristic != null) {
                gatt.setCharacteristicNotification(characteristic, true)
                val descriptor = characteristic.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
                if (descriptor != null) {
                    descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    gatt.writeDescriptor(descriptor)
                    Log.d(tag, "BLE Telemetry characteristic configured successfully.")
                }
            } else {
                Log.e(tag, "Telemetry characteristic not found.")
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val data = characteristic.value ?: return
            parseBleData(data)
        }
    }
    // Parse data from physical BLE device
    private fun parseBleData(data: ByteArray) {
        try {
            var rawPitch = 0f
            var rawRoll = 0f
            var isDrillingFromBle = isDrillingSimulated.value

            val str = String(data, Charsets.UTF_8).trim()
            val parts = str.split(",")
            if (parts.size >= 3) {
                // ESP32 format: tilt, pitch_actual, roll, isMoving, isDrilling
                rawPitch = parts[1].toFloatOrNull() ?: 0f
                rawRoll = parts[2].toFloatOrNull() ?: 0f
                if (parts.size >= 5) {
                    isDrillingFromBle = parts[4].toIntOrNull() == 1
                }
            } else if (data.size >= 8) {
                val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
                rawPitch = buffer.float
                rawRoll = buffer.float
            }

            scope.launch {
                val alpha = _settings.value.filterAlpha
                val finalRawPitch = rawPitch
                val finalRawRoll = rawRoll

                val filteredPitch: Float
                val filteredRoll: Float

                if (isFilteringEnabled.value) {
                    filteredPitch = alpha * finalRawPitch + (1f - alpha) * lastFilteredPitch
                    filteredRoll = alpha * finalRawRoll + (1f - alpha) * lastFilteredRoll
                } else {
                    filteredPitch = finalRawPitch
                    filteredRoll = finalRawRoll
                }

                lastFilteredPitch = filteredPitch
                lastFilteredRoll = filteredRoll

                val devPitch = filteredPitch - homePitch
                val devRoll = filteredRoll - homeRoll

                val sample = TelemetrySample(
                    timestampMs = System.currentTimeMillis() - (if (_isSessionActive.value) sessionStartTime else 0L),
                    rawPitch = finalRawPitch,
                    rawRoll = finalRawRoll,
                    filteredPitch = filteredPitch,
                    filteredRoll = filteredRoll,
                    deviationPitch = devPitch,
                    deviationRoll = devRoll,
                    isDrilling = isDrillingFromBle
                )

                _currentSample.value = sample

                if (_isSessionActive.value) {
                    sessionSamples.add(sample)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to parse BLE telemetry packet", e)
        }
    }
}
