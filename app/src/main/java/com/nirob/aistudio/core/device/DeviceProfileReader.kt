package com.nirob.aistudio.core.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs

object DeviceProfileReader {

    fun read(context: Context): DeviceProfile {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val storage = StatFs(Environment.getDataDirectory().absolutePath)
        val totalStorage = storage.blockCountLong * storage.blockSizeLong
        val availableStorage =
            storage.availableBlocksLong * storage.blockSizeLong

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }

        return DeviceProfile(
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            soc = soc,
            androidVersion = Build.VERSION.RELEASE,
            sdkVersion = Build.VERSION.SDK_INT,
            cpuArchitecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            totalRamBytes = memoryInfo.totalMem,
            availableRamBytes = memoryInfo.availMem,
            appMemoryClassMb = activityManager.memoryClass,
            lowRamDevice = activityManager.isLowRamDevice,
            totalStorageBytes = totalStorage,
            availableStorageBytes = availableStorage
        )
    }
}
