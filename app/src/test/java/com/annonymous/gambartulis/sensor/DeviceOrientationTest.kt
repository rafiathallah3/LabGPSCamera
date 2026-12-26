package com.annonymous.gambartulis.sensor

import android.view.OrientationEventListener
import android.view.Surface
import com.annonymous.gambartulis.model.DeviceOrientation
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceOrientationTest {

    @Test
    fun resolveDeviceOrientation_cardinalAnglesMapCorrectly() {
        assertEquals(
            DeviceOrientation.PORTRAIT,
            resolveDeviceOrientation(0, DeviceOrientation.LANDSCAPE_LEFT)
        )
        assertEquals(
            DeviceOrientation.PORTRAIT,
            resolveDeviceOrientation(350, DeviceOrientation.LANDSCAPE_RIGHT)
        )
        assertEquals(
            DeviceOrientation.LANDSCAPE_RIGHT,
            resolveDeviceOrientation(90, DeviceOrientation.PORTRAIT)
        )
        assertEquals(
            DeviceOrientation.UPSIDE_DOWN,
            resolveDeviceOrientation(180, DeviceOrientation.PORTRAIT)
        )
        assertEquals(
            DeviceOrientation.LANDSCAPE_LEFT,
            resolveDeviceOrientation(270, DeviceOrientation.PORTRAIT)
        )
    }

    @Test
    fun resolveDeviceOrientation_deadzonePreservesCurrentOrientation() {
        assertEquals(
            DeviceOrientation.PORTRAIT,
            resolveDeviceOrientation(45, DeviceOrientation.PORTRAIT)
        )
        assertEquals(
            DeviceOrientation.LANDSCAPE_RIGHT,
            resolveDeviceOrientation(135, DeviceOrientation.LANDSCAPE_RIGHT)
        )
        assertEquals(
            DeviceOrientation.UPSIDE_DOWN,
            resolveDeviceOrientation(225, DeviceOrientation.UPSIDE_DOWN)
        )
        assertEquals(
            DeviceOrientation.LANDSCAPE_LEFT,
            resolveDeviceOrientation(315, DeviceOrientation.LANDSCAPE_LEFT)
        )
        assertEquals(
            DeviceOrientation.LANDSCAPE_LEFT,
            resolveDeviceOrientation(
                OrientationEventListener.ORIENTATION_UNKNOWN,
                DeviceOrientation.LANDSCAPE_LEFT
            )
        )
    }

    @Test
    fun deviceOrientation_surfaceAndOverlayAnglesMatchCameraXContract() {
        assertEquals(Surface.ROTATION_0, DeviceOrientation.PORTRAIT.surfaceRotation)
        assertEquals(0f, DeviceOrientation.PORTRAIT.overlayRotationDegrees, 0.001f)

        assertEquals(Surface.ROTATION_90, DeviceOrientation.LANDSCAPE_LEFT.surfaceRotation)
        assertEquals(90f, DeviceOrientation.LANDSCAPE_LEFT.overlayRotationDegrees, 0.001f)

        assertEquals(Surface.ROTATION_180, DeviceOrientation.UPSIDE_DOWN.surfaceRotation)
        assertEquals(180f, DeviceOrientation.UPSIDE_DOWN.overlayRotationDegrees, 0.001f)

        assertEquals(Surface.ROTATION_270, DeviceOrientation.LANDSCAPE_RIGHT.surfaceRotation)
        assertEquals(-90f, DeviceOrientation.LANDSCAPE_RIGHT.overlayRotationDegrees, 0.001f)
    }
}
