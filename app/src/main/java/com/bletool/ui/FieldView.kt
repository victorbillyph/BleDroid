package com.bletool.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGattCharacteristic
import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.bletool.ble.BleManager
import com.bletool.ble.UiField
import com.bletool.ble.UiPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * A single characteristic rendered according to its [UiField] type.
 * Handles binding to live GATT values and write actions for writable fields.
 */
@SuppressLint("ViewConstructor")
class FieldView(
    context: Context,
    private val bleManager: BleManager,
    private val characteristic: BluetoothGattCharacteristic?,
    private val field: UiField,
    private val preset: UiPreset?
) : LinearLayout(context) {

    private val valueText = TextView(context).apply {
        textSize = 18f
        setTypeface(null, Typeface.BOLD)
        setTextColor(0xFF222222.toInt())
        text = "--"
    }

    init {
        orientation = VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(12))

        // Label row
        addView(TextView(context).apply {
            text = field.label
            textSize = 14f
            setTextColor(0xFF666666.toInt())
        })

        when (field.type) {
            UiPreset.FieldKind.PERCENT -> buildPercent()
            UiPreset.FieldKind.INPUT -> buildInput()
            UiPreset.FieldKind.MONITOR -> buildMonitor()
            else -> {
                addView(valueText)
                // provide a "read" button for generic/valid fields
                if (characteristic != null && characteristic.properties and
                    BluetoothGattCharacteristic.PROPERTY_READ != 0
                ) {
                    addView(makeButton("Ler") { bleManager.readCharacteristic(characteristic) })
                }
            }
        }

        // Observe live values for this characteristic
        if (characteristic != null) {
            CoroutineScope(Dispatchers.Main).launch {
                bleManager.characteristicValues.collect { map ->
                    map[field.uuid]?.let { raw ->
                        updateDisplay(raw)
                    }
                }
            }
        }
    }

    private fun buildPercent() {
        val progress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
        }
        addView(progress)
        addView(valueText)

        // remember progress for updates
        progressBar = progress
    }

    private fun buildInput() {
        val input = EditText(context).apply {
            hint = "Digite o texto/mensagem…"
            setSingleLine(true)
        }
        addView(input)

        val send = makeButton("Enviar") {
            val text = input.text.toString()
            if (text.isNotEmpty() && characteristic != null) {
                bleManager.writeCharacteristic(characteristic, text.toByteArray(Charsets.UTF_8))
            }
        }
        addView(send)
        inputEdit = input
    }

    private fun buildMonitor() {
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(120)
            )
            setBackgroundColor(0xFFF0F0F0.toInt())
        }
        val monitor = TextView(context).apply {
            text = "— aguardando dados —"
            textSize = 14f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setTextColor(0xFF333333.toInt())
        }
        scroll.addView(monitor)
        addView(scroll)
        monitorText = monitor
    }

    private fun makeButton(label: String, action: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF1A73E8.toInt())
            setOnClickListener { action() }
        }
    }

    // Cached widgets for live updates
    private var progressBar: ProgressBar? = null
    private var monitorText: TextView? = null
    private var inputEdit: EditText? = null

    @SuppressLint("SetTextI18n")
    private fun updateDisplay(raw: ByteArray) {
        val formatted = if (preset != null) preset.formatValue(field, raw) else toHex(raw)

        when (field.type) {
            UiPreset.FieldKind.PERCENT -> {
                val pct = preset?.asPercent(field, raw)
                progressBar?.progress = pct ?: 0
                valueText.text = formatted
            }
            UiPreset.FieldKind.MONITOR -> {
                val current = monitorText?.text?.toString() ?: ""
                val newText = if (current.startsWith("—")) formatted else "$current\n$formatted"
                monitorText?.text = newText
            }
            else -> valueText.text = formatted
        }
    }

    private fun toHex(value: ByteArray): String =
        value.joinToString(" ") { "%02X".format(it) }

    private fun dp(v: Int): Int =
        (v * context.resources.displayMetrics.density).toInt()
}
