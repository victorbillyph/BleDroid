package com.bletool.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bletool.R
import com.bletool.ble.BleDevice
import com.bletool.databinding.ItemDeviceBinding

class DeviceAdapter(
    private val onClick: (BleDevice) -> Unit
) : ListAdapter<BleDevice, DeviceAdapter.DeviceViewHolder>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<BleDevice>() {
            override fun areItemsTheSame(oldItem: BleDevice, newItem: BleDevice) =
                oldItem.address == newItem.address

            override fun areContentsTheSame(oldItem: BleDevice, newItem: BleDevice) =
                oldItem == newItem
        }
    }

    inner class DeviceViewHolder(val binding: ItemDeviceBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(device: BleDevice) {
            binding.tvName.text = device.name ?: binding.root.context.getString(R.string.device_name_unknown)
            binding.tvAddress.text = device.address
            binding.tvRssi.text = "${device.rssi} dBm"
            binding.root.setOnClickListener { onClick(device) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding = ItemDeviceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DeviceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
