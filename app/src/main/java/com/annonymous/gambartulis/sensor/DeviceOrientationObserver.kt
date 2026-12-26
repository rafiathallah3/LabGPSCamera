package com.annonymous.gambartulis.sensor

import android.content.Context
import android.hardware.SensorManager
import android.view.OrientationEventListener
import com.annonymous.gambartulis.model.DeviceOrientation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Resolves raw clockwise device degrees (0..359) into one of the four discrete orientations
 * with a ±25° acceptance band around each cardinal axis (40° deadzone hysteresis near diagonals).
 */
fun resolveDeviceOrientation(
    degrees: Int,
    current: DeviceOrientation
): DeviceOrientation {
    if (degrees == OrientationEventListener.ORIENTATION_UNKNOWN || degrees < 0) {
        return current
    }
    val normalized = ((degrees % 360) + 360) % 360
    return when {
        normalized >= 335 || normalized <= 25 -> DeviceOrientation.PORTRAIT
        normalized in 65..115 -> DeviceOrientation.LANDSCAPE_RIGHT
        normalized in 155..205 -> DeviceOrientation.UPSIDE_DOWN
        normalized in 245..295 -> DeviceOrientation.LANDSCAPE_LEFT
        else -> current
    }
}

class DeviceOrientationObserver(context: Context) {
    private val _orientation = MutableStateFlow(DeviceOrientation.PORTRAIT)
    val orientation: StateFlow<DeviceOrientation> = _orientation.asStateFlow()

    private val listener = object : OrientationEventListener(
        context.applicationContext,
        SensorManager.SENSOR_DELAY_UI
    ) {
        override fun onOrientationChanged(degrees: Int) {
            val resolved = resolveDeviceOrientation(degrees, _orientation.value)
            if (resolved != _orientation.value) {
                _orientation.value = resolved
            }
        }
    }

    fun start() {
        if (listener.canDetectOrientation()) {
            listener.enable()
        }
    }

    fun stop() {
        listener.disable()
    }
}
