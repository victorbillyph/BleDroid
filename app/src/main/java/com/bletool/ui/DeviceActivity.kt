package com.bletool.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGattCharacteristic
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bletool.R
import com.bletool.ble.BleManager
import com.bletool.ble.BleService
import com.bletool.ble.UiPreset
import com.bletool.ble.UiField
import com.bletool.ble.UiPresetRegistry
import com.bletool.databinding.ActivityDeviceBinding
import kotlinx.coroutines.launch

class DeviceActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ADDRESS = "extra_address"
        const val EXTRA_NAME = "extra_name"
    }

    private lateinit var binding: ActivityDeviceBinding
    private lateinit var bleManager: BleManager
    private lateinit var address: String
    private var deviceName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeviceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bleManager = BleManager(this)
        address = intent.getStringExtra(EXTRA_ADDRESS) ?: ""
        deviceName = intent.getStringExtra(EXTRA_NAME) ?: "Dispositivo"

        binding.tvDeviceName.text = deviceName
        binding.tvDeviceAddress.text = address

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnDisconnect.setOnClickListener { bleManager.disconnect() }

        lifecycleScope.launch {
            bleManager.connectionState.collect { state ->
                when (state) {
                    BleManager.ConnectionState.Connecting ->
                        binding.tvStatus.text = getString(R.string.connecting)
                    BleManager.ConnectionState.Connected ->
                        binding.tvStatus.text = getString(R.string.connected)
                    BleManager.ConnectionState.Disconnected ->
                        binding.tvStatus.text = getString(R.string.disconnected)
                    BleManager.ConnectionState.DiscoveringServices -> {
                        binding.tvStatus.text = getString(R.string.discovering_services)
                        binding.serviceContainer.removeAllViews()
                    }
                    BleManager.ConnectionState.ServicesDiscovered ->
                        binding.tvStatus.text = getString(R.string.connected)
                    is BleManager.ConnectionState.Error -> {
                        binding.tvStatus.text = state.message
                        Toast.makeText(this@DeviceActivity, state.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        lifecycleScope.launch {
            bleManager.services.collect { services ->
                renderServices(services)
            }
        }

        // Auto-connect on open
        bleManager.connect(address, deviceName)
    }

    /** Build the adaptive UI from discovered services. */
    @SuppressLint("SetTextI18n")
    private fun renderServices(services: List<BleService>) {
        binding.serviceContainer.removeAllViews()

        if (services.isEmpty()) {
            val tv = TextView(this).apply {
                text = getString(R.string.no_services)
                setTextColor(0xFF888888.toInt())
                textSize = 16f
                setPadding(24, 24, 24, 24)
            }
            binding.serviceContainer.addView(tv)
            return
        }

        for (bleService in services) {
            val preset = bleService.preset
            if (preset != null) {
                // Known service -> render friendly preset UI
                binding.serviceContainer.addView(
                    HeadingView(this, preset.title, preset.type.name)
                )
                for (field in preset.fields) {
                    // find the matching characteristic
                    val characteristic = bleService.characteristics
                        .firstOrNull { it.uuid == field.uuid }
                    binding.serviceContainer.addView(
                        FieldView(
                            context = this,
                            bleManager = bleManager,
                            characteristic = characteristic,
                            field = field,
                            preset = preset
                        )
                    )
                }
            } else {
                // Unknown service -> generic listing
                binding.serviceContainer.addView(
                    HeadingView(this, getString(R.string.unknown_service) + " " + shortUuid(bleService.service.uuid), "GENERIC")
                )
                for (ch in bleService.characteristics) {
                    binding.serviceContainer.addView(
                        FieldView(
                            context = this,
                            bleManager = bleManager,
                            characteristic = ch,
                            field = UiField(
                                uuid = ch.uuid,
                                label = UiPresetRegistry.friendlyName(ch.uuid),
                                type = UiPreset.FieldKind.RAW,
                                writable = ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0
                            ),
                            preset = null
                        )
                    )
                }
            }
        }
    }

    private fun shortUuid(uuid: java.util.UUID): String {
        val s = uuid.toString().uppercase()
        return if (s.startsWith("0000")) s.substring(4, 8) else s
    }

    override fun onDestroy() {
        super.onDestroy()
        bleManager.close()
    }
}
