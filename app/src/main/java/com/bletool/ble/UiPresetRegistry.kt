package com.bletool.ble

import android.bluetooth.BluetoothGattService
import java.util.UUID

/**
 * Registry of known BLE service/characteristic UUIDs, mapping them to
 * friendly UI presets. Extend by adding entries to [SERVICE_PRESETS]
 * and [CHARACTERISTIC_LABELS].
 */
object UiPresetRegistry {

    // --- Standard service UUIDs (16-bit allocated by Bluetooth SIG) ---
    private val BATTERY_SERVICE = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    private val DEVICE_INFO_SERVICE = UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")
    private val HEART_RATE_SERVICE = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
    private val LOCATION_AND_NAV_SERVICE = UUID.fromString("00001819-0000-1000-8000-00805f9b34fb")

    // --- Common characteristics ---
    private val BATTERY_LEVEL = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
    private val MANUFACTURER_NAME = UUID.fromString("00002a29-0000-1000-8000-00805f9b34fb")
    private val MODEL_NUMBER = UUID.fromString("00002a24-0000-1000-8000-00805f9b34fb")
    private val FIRMWARE_REV = UUID.fromString("00002a26-0000-1000-8000-00805f9b34fb")
    private val HEART_RATE_MEASUREMENT = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    private val LOCATION_AND_SPEED = UUID.fromString("00002a67-0000-1000-8000-00805f9b34fb")

    // --- Nordic UART Service (NUS) UUIDs ---
    private val UART_SERVICE = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")
    private val UART_RX = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e")
    private val UART_TX = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e")

    /**
     * Match a service against known presets. Returns null if unknown,
     * in which case a generic renderer is used by the UI.
     */
    fun match(service: BluetoothGattService): UiPreset? {
        val uuid = service.uuid
        return when (uuid) {
            BATTERY_SERVICE -> UiPreset(
                type = PresetType.BATTERY,
                title = "Bateria",
                fields = listOf(
                    UiField(
                        uuid = BATTERY_LEVEL,
                        label = "Nível de carga",
                        type = UiPreset.FieldKind.PERCENT
                    )
                )
            )

            DEVICE_INFO_SERVICE -> UiPreset(
                type = PresetType.DEVICE_INFO,
                title = "Informações do dispositivo",
                fields = listOf(
                    UiField(MANUFACTURER_NAME, "Fabricante", UiPreset.FieldKind.TEXT),
                    UiField(MODEL_NUMBER, "Modelo", UiPreset.FieldKind.TEXT),
                    UiField(FIRMWARE_REV, "Firmware", UiPreset.FieldKind.TEXT)
                )
            )

            HEART_RATE_SERVICE -> UiPreset(
                type = PresetType.HEART_RATE,
                title = "Frequência cardíaca",
                fields = listOf(
                    UiField(
                        uuid = HEART_RATE_MEASUREMENT,
                        label = "Batimentos",
                        type = UiPreset.FieldKind.NUMBER
                    )
                )
            )

            LOCATION_AND_NAV_SERVICE -> UiPreset(
                type = PresetType.GPS,
                title = "GPS / Localização",
                fields = listOf(
                    UiField(
                        uuid = LOCATION_AND_SPEED,
                        label = "Coordenadas / Velocidade",
                        type = UiPreset.FieldKind.LOCATION
                    )
                )
            )

            UART_SERVICE -> UiPreset(
                type = PresetType.UART,
                title = "UART (Serial)",
                fields = listOf(
                    UiField(
                        uuid = UART_TX,
                        label = "ENVIAR dados",
                        type = UiPreset.FieldKind.INPUT,
                        writable = true
                    ),
                    UiField(
                        uuid = UART_RX,
                        label = "Dados recebidos",
                        type = UiPreset.FieldKind.MONITOR
                    )
                )
            )

            else -> null
        }
    }

    /** Returns true if the given characteristic should auto-enable notifications. */
    fun isNotifyTarget(uuid: UUID): Boolean = uuid in setOf(
        BATTERY_LEVEL,
        HEART_RATE_MEASUREMENT,
        LOCATION_AND_SPEED,
        UART_RX
    )

    /** Human readable label for a raw characteristic UUID. */
    fun friendlyName(uuid: UUID): String = when (uuid) {
        BATTERY_LEVEL -> "Nível de bateria"
        HEART_RATE_MEASUREMENT -> "Medição de batimentos"
        MANUFACTURER_NAME -> "Fabricante"
        MODEL_NUMBER -> "Modelo"
        FIRMWARE_REV -> "Firmware"
        LOCATION_AND_SPEED -> "Localização e velocidade"
        UART_RX -> "UART RX"
        UART_TX -> "UART TX"
        else -> uuid.toString()
    }
}
