package com.bletool.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

/** Data class holding a scanned BLE result. */
data class BleDevice(
    val address: String,
    val name: String?,
    val rssi: Int
)

/** Wraps a discovered GATT service + its characteristics into displayable data. */
data class BleService(
    val service: BluetoothGattService,
    val characteristics: List<BluetoothGattCharacteristic>,
    val preset: UiPreset?
)

/**
 * Central BLE manager. Handles scanning, connection, and GATT discovery.
 * Exposes state via [StateFlow]s so the UI can reactively update.
 */
class BleManager(private val context: Context) {

    companion object {
        private const val TAG = "BleManager"
        val CLIENT_CHARACTERISTIC_CONFIG =
            UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val adapter: BluetoothAdapter? = bluetoothManager.adapter

    private val mainHandler = Handler(Looper.getMainLooper())

    // --- State ---
    private val _scannedDevices = MutableStateFlow<List<BleDevice>>(emptyList())
    val scannedDevices: StateFlow<List<BleDevice>> = _scannedDevices

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState

    private val _services = MutableStateFlow<List<BleService>>(emptyList())
    val services: StateFlow<List<BleService>> = _services

    private val _characteristicValues = MutableStateFlow<Map<UUID, ByteArray>>(emptyMap())
    val characteristicValues: StateFlow<Map<UUID, ByteArray>> = _characteristicValues

    var gatt: BluetoothGatt? = null
        private set

    sealed class ConnectionState {
        data object Disconnected : ConnectionState()
        data object Connecting : ConnectionState()
        data object Connected : ConnectionState()
        data object DiscoveringServices : ConnectionState()
        data object ServicesDiscovered : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    /** Returns true if all runtime permissions required for scanning are granted. */
    fun hasPermissions(): Boolean {
        val needed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return needed.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = device.name ?: "Dispositivo desconhecido"
            val address = device.address ?: return
            val rssi = result.rssi

            val updated = _scannedDevices.value.toMutableList()
            val index = updated.indexOfFirst { it.address == address }
            val entry = BleDevice(address, name, rssi)
            if (index >= 0) {
                updated[index] = entry
            } else {
                updated.add(entry)
            }
            _scannedDevices.value = updated.sortedByDescending { it.rssi }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Scan failed: $errorCode")
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!hasPermissions()) {
            _connectionState.value =
                ConnectionState.Error("Permissões de Bluetooth não concedidas")
            return
        }
        val btAdapter = adapter ?: return
        if (!btAdapter.isEnabled) return

        // Always start fresh scan
        if (_isScanning.value) stopScan()
        _scannedDevices.value = emptyList()
        _isScanning.value = true

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        // No filters -> discover all LE devices
        btAdapter.bluetoothLeScanner?.startScan(null, settings, scanCallback)

        // Auto-stop after 30s to save battery
        mainHandler.postDelayed({ if (_isScanning.value) stopScan() }, 30_000L)
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (_isScanning.value) {
            adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        }
        _isScanning.value = false
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, name: String?) {
        val btAdapter = adapter ?: return
        _connectionState.value = ConnectionState.Connecting

        val device: BluetoothDevice = try {
            btAdapter.getRemoteDevice(address)
        } catch (e: IllegalArgumentException) {
            _connectionState.value = ConnectionState.Error("Endereço inválido")
            return
        }

        // Disconnect previous gatt if any
        gatt?.close()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            @Suppress("DEPRECATION")
            gatt = device.connectGatt(context, false, gattCallback)
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d(TAG, "Connection state: $status -> $newState")
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    _connectionState.value = ConnectionState.Connected
                    _connectionState.value = ConnectionState.DiscoveringServices
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    _connectionState.value = ConnectionState.Disconnected
                    _services.value = emptyList()
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val list = gatt.services.map { svc ->
                    BleService(
                        service = svc,
                        characteristics = svc.characteristics ?: emptyList(),
                        preset = UiPresetRegistry.match(svc)
                    )
                }
                _services.value = list
                _connectionState.value = ConnectionState.ServicesDiscovered

                // Auto-enable notifications for characteristics that support it
                // and belong to presets (battery, UART RX, etc.)
                enableNotificationsForPresets()
            } else {
                _connectionState.value = ConnectionState.Error("Falha ao descobrir serviços")
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                updateCharacteristicValue(characteristic.uuid, characteristic.value)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            updateCharacteristicValue(characteristic.uuid, characteristic.value)
        }
    }

    private fun updateCharacteristicValue(uuid: UUID, value: ByteArray?) {
        if (value == null) return
        val map = _characteristicValues.value.toMutableMap()
        map[uuid] = value
        _characteristicValues.value = map
    }

    /** Enable notifications/indications for characteristics flagged by presets. */
    @SuppressLint("MissingPermission")
    private fun enableNotificationsForPresets() {
        val g = gatt ?: return
        val targets = _services.value
            .flatMap { bs ->
                bs.characteristics.map { ch -> bs.service to ch }
            }
            .filter { (_, ch) ->
                UiPresetRegistry.isNotifyTarget(ch.uuid)
            }

        for ((service, characteristic) in targets) {
            val hasNotify = characteristic.properties and
                BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0
            val hasIndicate = characteristic.properties and
                BluetoothGattCharacteristic.PROPERTY_INDICATE != 0

            if (hasNotify || hasIndicate) {
                g.setCharacteristicNotification(characteristic, true)
                val descriptor = characteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG)
                if (descriptor != null) {
                    descriptor.value =
                        if (hasNotify) BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        else BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                    g.writeDescriptor(descriptor)
                }
            }
        }
    }

    /** Read a characteristic value. */
    @SuppressLint("MissingPermission")
    fun readCharacteristic(characteristic: BluetoothGattCharacteristic) {
        gatt?.readCharacteristic(characteristic)
    }

    /** Write a value to a characteristic. */
    @SuppressLint("MissingPermission")
    fun writeCharacteristic(characteristic: BluetoothGattCharacteristic, value: ByteArray) {
        val g = gatt ?: return
        val writeType = if (
            characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0
        ) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        characteristic.writeType = writeType
        characteristic.value = value
        g.writeCharacteristic(characteristic)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        gatt?.disconnect()
    }

    @SuppressLint("MissingPermission")
    fun close() {
        stopScan()
        gatt?.close()
        gatt = null
        _connectionState.value = ConnectionState.Disconnected
        _services.value = emptyList()
    }
}
