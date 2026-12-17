package com.example.core.window

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper

object GestureSystemHelper {

    @Volatile
    private var torchStateKnownOn: Boolean = false

    @Volatile
    private var torchCallbackRegistered: Boolean = false

    fun isTorchKnownOn(): Boolean = torchStateKnownOn

    @SuppressLint("WrongConstant")
    fun expandNotificationShade(context: Context): Boolean {
        return runCatching {
            val service = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expandMethod = statusBarManager.getMethod("expandNotificationsPanel")
            expandMethod.invoke(service)
            true
        }.getOrDefault(false)
    }

    fun toggleFlashlight(context: Context): Boolean? {
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
            ensureTorchCallback(cm)

            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && (lensFacing == CameraCharacteristics.LENS_FACING_BACK || lensFacing == null)
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return null

            val nextState = !torchStateKnownOn
            cm.setTorchMode(cameraId, nextState)
            torchStateKnownOn = nextState
            nextState
        }.getOrNull()
    }

    private fun ensureTorchCallback(cm: CameraManager) {
        if (torchCallbackRegistered) return
        runCatching {
            cm.registerTorchCallback(
                object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        torchStateKnownOn = enabled
                    }
                },
                Handler(Looper.getMainLooper())
            )
            torchCallbackRegistered = true
        }
    }
}
