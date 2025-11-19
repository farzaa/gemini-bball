package com.example.bballwithai.service

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.Executor

/**
 * Controller for CameraX operations
 */
class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var imageAnalysis: ImageAnalysis? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDuration = MutableStateFlow(0L)
    val recordingDuration: StateFlow<Long> = _recordingDuration.asStateFlow()

    private var recordingStartTime = 0L
    private val mainExecutor: Executor = ContextCompat.getMainExecutor(context)

    /**
     * Starts the camera with preview and analysis
     */
    suspend fun startCamera(
        previewView: PreviewView,
        imageAnalyzer: ImageAnalysis.Analyzer
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProvider = cameraProviderFuture.get()

        // Preview use case
        val preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

        // Image analysis use case for pose detection
        imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(Size(640, 480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also {
                it.setAnalyzer(mainExecutor, imageAnalyzer)
            }

        // Video capture use case
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD))
            .build()

        videoCapture = VideoCapture.withOutput(recorder)

        // Select back camera
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            // Unbind all use cases before rebinding
            cameraProvider?.unbindAll()

            // Bind use cases to camera
            cameraProvider?.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageAnalysis,
                videoCapture
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Starts video recording
     */
    fun startRecording(outputFile: File, onError: (String) -> Unit) {
        val videoCapture = this.videoCapture ?: run {
            onError("Camera not initialized")
            return
        }

        val fileOutputOptions = FileOutputOptions.Builder(outputFile).build()

        recording = videoCapture.output
            .prepareRecording(context, fileOutputOptions)
            .start(mainExecutor) { recordEvent ->
                when (recordEvent) {
                    is VideoRecordEvent.Start -> {
                        _isRecording.value = true
                        recordingStartTime = System.currentTimeMillis()
                    }

                    is VideoRecordEvent.Finalize -> {
                        if (recordEvent.hasError()) {
                            onError("Recording error: ${recordEvent.error}")
                        }
                        _isRecording.value = false
                        _recordingDuration.value = 0L
                    }

                    is VideoRecordEvent.Status -> {
                        _recordingDuration.value = System.currentTimeMillis() - recordingStartTime
                    }
                }
            }
    }

    /**
     * Stops video recording
     */
    fun stopRecording() {
        recording?.stop()
        recording = null
    }

    /**
     * Pauses the image analyzer
     */
    fun pauseAnalysis() {
        imageAnalysis?.clearAnalyzer()
    }

    /**
     * Resumes the image analyzer
     */
    fun resumeAnalysis(analyzer: ImageAnalysis.Analyzer) {
        imageAnalysis?.setAnalyzer(mainExecutor, analyzer)
    }

    /**
     * Releases camera resources
     */
    fun shutdown() {
        recording?.stop()
        cameraProvider?.unbindAll()
        cameraProvider = null
        videoCapture = null
        imageAnalysis = null
    }
}
