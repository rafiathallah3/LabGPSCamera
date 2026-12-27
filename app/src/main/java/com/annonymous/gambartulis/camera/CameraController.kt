package com.annonymous.gambartulis.camera

import android.content.Context
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import com.annonymous.gambartulis.model.CameraFacing
import com.annonymous.gambartulis.model.DeviceOrientation
import com.annonymous.gambartulis.model.FlashSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CapturedRawPhoto(
    val jpegBytes: ByteArray,
    val rotationDegrees: Int
)

data class CameraZoomState(
    val currentRatio: Float = 1f,
    val minRatio: Float = 1f,
    val maxRatio: Float = 1f
)

class CameraController(private val context: Context) {
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var zoomLiveData: LiveData<ZoomState>? = null
    private var zoomObserver: Observer<ZoomState>? = null

    private val _zoomState = MutableStateFlow(CameraZoomState())
    val zoomState: StateFlow<CameraZoomState> = _zoomState.asStateFlow()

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
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setResolutionSelector(captureResolution)
                    .setFlashMode(flash.toCameraXFlashMode())
                    .setTargetRotation(orientation.surfaceRotation)
                    .build()

                val selector = when (facing) {
                    CameraFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    CameraFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                detachZoomObserver()
                provider.unbindAll()
                val boundCamera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                camera = boundCamera
                imageCapture = capture

                val liveData = boundCamera.cameraInfo.zoomState
                val observer = Observer<ZoomState> { state ->
                    _zoomState.value = CameraZoomState(
                        currentRatio = state.zoomRatio,
                        minRatio = state.minZoomRatio,
                        maxRatio = state.maxZoomRatio
                    )
                }
                liveData.observe(lifecycleOwner, observer)
                zoomLiveData = liveData
                zoomObserver = observer
            } catch (err: Exception) {
                Log.e(TAG, "Failed to bind CameraX use cases", err)
                onError("Failed to initialize camera")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun setZoomRatio(ratio: Float) {
        val cam = camera ?: return
        val bounds = _zoomState.value
        val clamped = ratio.coerceIn(bounds.minRatio, bounds.maxRatio)
        cam.cameraControl.setZoomRatio(clamped)
    }

    fun resetZoom() {
        setZoomRatio(1f)
    }

    fun focusAt(previewView: PreviewView, x: Float, y: Float) {
        val cam = camera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        )
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    private fun detachZoomObserver() {
        val liveData = zoomLiveData
        val observer = zoomObserver
        if (liveData != null && observer != null) {
            runCatching { liveData.removeObserver(observer) }
        }
        zoomLiveData = null
        zoomObserver = null
    }

    fun updateFlash(flash: FlashSetting) {
        imageCapture?.flashMode = flash.toCameraXFlashMode()
    }

    fun updateTargetRotation(orientation: DeviceOrientation) {
        imageCapture?.targetRotation = orientation.surfaceRotation
    }

    suspend fun captureRawJpeg(
        orientation: DeviceOrientation,
        onCaptureStarted: () -> Unit = {}
    ): CapturedRawPhoto =
        suspendCancellableCoroutine { cont ->
            val capture = imageCapture
            if (capture == null) {
                cont.resumeWithException(IllegalStateException("Camera is not ready"))
                return@suspendCancellableCoroutine
            }

            // Fire flash callback once at exact sensor shutter start (fallback in onCaptureSuccess for older OEMs) 27/12/2026 18:07
            val notified = AtomicBoolean(false)
            fun notifyStartedOnce() {
                if (notified.compareAndSet(false, true)) {
                    onCaptureStarted()
                }
            }

            capture.targetRotation = orientation.surfaceRotation
            capture.takePicture(
                cameraExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureStarted() {
                        notifyStartedOnce()
                    }

                    override fun onCaptureSuccess(image: ImageProxy) {
                        notifyStartedOnce()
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
        detachZoomObserver()
        camera = null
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
