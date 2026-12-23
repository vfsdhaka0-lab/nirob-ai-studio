package com.nirob.aistudio.core.device

data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val soc: String,
    val androidVersion: String,
    val sdkVersion: Int,
    val cpuArchitecture: String,
    val supportedAbis: List<String>,
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val appMemoryClassMb: Int,
    val lowRamDevice: Boolean,
    val totalStorageBytes: Long,
    val availableStorageBytes: Long
)
