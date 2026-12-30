package com.trousse.light

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

/** The flash of the camera as a lamp. This needs no camera permission. */
class Torch(context: Context) {
    private val manager = context.getSystemService(CameraManager::class.java)
    private val cameraId: String? = findCamera()

    val isAvailable: Boolean = cameraId != null

    /** The strongest level, or 1 if the brightness can't be changed. */
    val maxLevel: Int = characteristic(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1

    val defaultLevel: Int = characteristic(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: 1

    /** Returns whether it worked. It fails while another app uses the camera. */
    fun turnOn(level: Int): Boolean = control { id ->
        if (maxLevel > 1) {
            manager.turnOnTorchWithStrengthLevel(id, level.coerceIn(1, maxLevel))
        } else {
            manager.setTorchMode(id, true)
        }
    }

    fun turnOff(): Boolean = control { id -> manager.setTorchMode(id, false) }

    private fun findCamera(): String? = try {
        val withFlash = manager.cameraIdList.filter { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        withFlash.find { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_BACK
        } ?: withFlash.firstOrNull()
    } catch (_: CameraAccessException) {
        null
    }

    private fun <T> characteristic(key: CameraCharacteristics.Key<T>): T? = try {
        cameraId?.let { manager.getCameraCharacteristics(it).get(key) }
    } catch (_: CameraAccessException) {
        null
    }

    private fun control(action: (String) -> Unit): Boolean {
        val id = cameraId ?: return false
        return try {
            action(id)
            true
        } catch (_: CameraAccessException) {
            false
        } catch (_: IllegalArgumentException) {
            // The camera was disconnected
            false
        }
    }
}
