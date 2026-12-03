package com.bletool.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bletool.ble.BleDevice
import com.bletool.ble.BleManager
import com.bletool.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var bleManager: BleManager
    private lateinit var adapter: DeviceAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bleManager = BleManager(this)

        adapter = DeviceAdapter { device -> onDeviceClicked(device) }
        binding.recyclerDevices.layoutManager = LinearLayoutManager(this)
        binding.recyclerDevices.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener {
            bleManager.startScan()
            binding.swipeRefresh.isRefreshing = false
        }

        binding.btnScan.setOnClickListener {
            if (bleManager.isScanning.value) {
                bleManager.stopScan()
            } else {
                if (!bleManager.hasPermissions()) {
                    Toast.makeText(
                        this,
                        getString(com.bletool.R.string.scanning_permission_needed),
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }
                bleManager.startScan()
            }
        }

        lifecycleScope.launch {
            bleManager.isScanning.collect { scanning ->
                binding.btnScan.text = getString(
                    if (scanning) com.bletool.R.string.stop else com.bletool.R.string.scan
                )
                binding.progressScan.alpha = if (scanning) 1f else 0f
            }
        }

        lifecycleScope.launch {
            bleManager.scannedDevices.collect { devices ->
                adapter.submitList(devices)
                binding.tvEmpty.alpha = if (devices.isEmpty()) 1f else 0f
            }
        }
    }

    private fun onDeviceClicked(device: BleDevice) {
        if (bleManager.isScanning.value) bleManager.stopScan()
        val intent = Intent(this, DeviceActivity::class.java).apply {
            putExtra(DeviceActivity.EXTRA_ADDRESS, device.address)
            putExtra(DeviceActivity.EXTRA_NAME, device.name)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        bleManager.close()
    }
}
