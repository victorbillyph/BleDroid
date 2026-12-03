package com.bletool.ble

import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import java.util.UUID

/** Known UI preset types the app can render. */
enum class PresetType {
    BATTERY,
    DEVICE_INFO,
    HEART_RATE,
    GPS,
    UART,
    GENERIC
}

/** Metadata describing how to render a single characteristic. */
data class UiField(
    val uuid: UUID,
    val label: String,
    val type: UiPreset.FieldKind,
    val units: String? = null,
    val writable: Boolean = false
)

/**
 * A UI preset matched to a GATT service. Contains a set of [UiField]s
 * describing how to render/bind each characteristic.
 */
data class UiPreset(
    val type: PresetType,
    val title: String,
    val fields: List<UiField>
) {
    enum class FieldKind {
        PERCENT,       // 0-100 progress bar
        TEMPERATURE,   // °C
        NUMBER,        // generic integer
        TEXT,          // ASCII string
        LOCATION,      // lat/lon
        SPEED,         // m/s or km/h
        INPUT,         // editable text input (UART TX)
        MONITOR,       // streaming text output (UART RX)
        RAW            // raw hex read/write
    }

    /** Convert raw bytes to a human readable string according to field kind. */
    fun formatValue(field: UiField, value: ByteArray?): String {
        if (value == null || value.isEmpty()) return "--"
        return when (field.type) {
            FieldKind.PERCENT -> "${value[0].toInt() and 0xFF}%"
            FieldKind.TEMPERATURE -> {
                // signed 8-bit, common in BLE thermometers
                val v = value[0].toInt()
                "$v°C"
            }
            FieldKind.NUMBER -> {
                when (value.size) {
                    1 -> (value[0].toInt() and 0xFF).toString()
                    2 -> ((value[1].toInt() and 0xFF) shl 8 or (value[0].toInt() and 0xFF)).toString()
                    4 -> {
                        var n = 0L
                        for (i in value.indices) n = n or ((value[i].toLong() and 0xFF) shl (8 * i))
                        n.toString()
                    }
                    else -> value.joinToString(" ") { "%02X".format(it) }
                }
            }
            FieldKind.TEXT, FieldKind.MONITOR -> value.toString(Charsets.UTF_8).trim()
            FieldKind.INPUT -> value.toString(Charsets.UTF_8).trim()
            FieldKind.LOCATION -> formatLocation(value)
            FieldKind.SPEED -> "${value[0].toInt() and 0xFF} m/s"
            FieldKind.RAW -> toHex(value)
        }
    }

    /** Get a numeric percent (0-100) for progress rendering, or null if N/A. */
    fun asPercent(field: UiField, value: ByteArray?): Int? {
        if (field.type != FieldKind.PERCENT) return null
        if (value == null || value.isEmpty()) return null
        return value[0].toInt() and 0xFF
    }

    private fun formatLocation(value: ByteArray): String {
        // Simple interpretation: 2x 32-bit little-endian floats (lat, lon)
        if (value.size < 8) return toHex(value)
        val latBits = bytesToInt(value, 0)
        val lonBits = bytesToInt(value, 4)
        val lat = java.lang.Float.intBitsToFloat(latBits)
        val lon = java.lang.Float.intBitsToFloat(lonBits)
        return "%.6f, %.6f".format(lat, lon)
    }

    private fun bytesToInt(b: ByteArray, offset: Int): Int {
        return (b[offset].toInt() and 0xFF) or
            ((b[offset + 1].toInt() and 0xFF) shl 8) or
            ((b[offset + 2].toInt() and 0xFF) shl 16) or
            ((b[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun toHex(value: ByteArray): String =
        value.joinToString(" ") { "%02X".format(it) }
}
