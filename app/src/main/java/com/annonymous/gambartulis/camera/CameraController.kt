package com.annonymous.gambartulis.camera

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.annonymous.gambartulis.model.CameraFacing
import com.annonymous.gambartulis.model.DeviceOrientation
import com.annonymous.gambartulis.model.FlashSetting
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CapturedRawPhoto(
    val jpegBytes: ByteArray,
    val rotationDegrees: Int
)

class CameraController(private val context: Context) {
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null

    fun bind(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        facing: CameraFacing,
        flash: FlashSetting,
        orientation: DeviceOrientation,
        onError: (String) -> Unit = {}
    ) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val previewResolution = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .build()

                val captureResolution = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(previewResolution)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setResolutionSelector(captureResolution)
                    .setFlashMode(flash.toCameraXFlashMode())
                    .setTargetRotation(orientation.surfaceRotation)
                    .build()

                val selector = when (facing) {
                    CameraFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    CameraFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                imageCapture = capture
            } catch (err: Exception) {
                Log.e(TAG, "Failed to bind CameraX use cases", err)
                onError("Failed to initialize camera")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun updateFlash(flash: FlashSetting) {
        imageCapture?.flashMode = flash.toCameraXFlashMode()
    }

    fun updateTargetRotation(orientation: DeviceOrientation) {
        imageCapture?.targetRotation = orientation.surfaceRotation
    }

    suspend fun captureRawJpeg(orientation: DeviceOrientation): CapturedRawPhoto =
        suspendCancellableCoroutine { cont ->
            val capture = imageCapture
            if (capture == null) {
                cont.resumeWithException(IllegalStateException("Camera is not ready"))
                return@suspendCancellableCoroutine
            }

            capture.targetRotation = orientation.surfaceRotation
            capture.takePicture(
                cameraExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        try {
                            val buffer = image.planes[0].buffer
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            val rotation = image.imageInfo.rotationDegrees
                            if (cont.isActive) {
                                cont.resume(CapturedRawPhoto(bytes, rotation))
                            }
                        } catch (err: Exception) {
                            if (cont.isActive) cont.resumeWithException(err)
                        } finally {
                            image.close()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (cont.isActive) cont.resumeWithException(exception)
                    }
                }
            )
        }

    fun shutdown() {
        runCatching { cameraProvider?.unbindAll() }
        cameraExecutor.shutdown()
    }

    private fun FlashSetting.toCameraXFlashMode(): Int = when (this) {
        FlashSetting.ON -> ImageCapture.FLASH_MODE_ON
        FlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
    }

    companion object {
        private const val TAG = "CameraController"
    }
}
