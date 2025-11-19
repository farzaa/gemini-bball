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
import com.example.bballwithai.utils.AppLogger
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
        AppLogger.logVideo("Starting camera initialization")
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

        AppLogger.logVideo("Image analysis configured - Resolution: 640x480, Format: RGBA_8888, Strategy: KEEP_ONLY_LATEST")

        // Video capture use case
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD))
            .build()

        videoCapture = VideoCapture.withOutput(recorder)
        AppLogger.logVideo("Video capture configured - Quality: HD")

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
            AppLogger.logVideo("Camera successfully bound with preview, image analysis, and video capture")
        } catch (e: Exception) {
            AppLogger.logVideoError("Failed to start camera", e)
            e.printStackTrace()
        }
    }

    /**
     * Starts video recording
     */
    fun startRecording(outputFile: File, onError: (String) -> Unit) {
        val videoCapture = this.videoCapture ?: run {
            AppLogger.logVideoError("Cannot start recording - camera not initialized")
            onError("Camera not initialized")
            return
        }

        AppLogger.logVideo("Starting video recording to: ${outputFile.absolutePath}")
        val fileOutputOptions = FileOutputOptions.Builder(outputFile).build()

        recording = videoCapture.output
            .prepareRecording(context, fileOutputOptions)
            .start(mainExecutor) { recordEvent ->
                when (recordEvent) {
                    is VideoRecordEvent.Start -> {
                        _isRecording.value = true
                        recordingStartTime = System.currentTimeMillis()
                        AppLogger.logVideo("Recording started successfully")
                    }

                    is VideoRecordEvent.Finalize -> {
                        val fileSize = if (outputFile.exists()) outputFile.length() else 0L
                        val fileSizeMB = fileSize / (1024f * 1024f)

                        if (recordEvent.hasError()) {
                            AppLogger.logVideoError("Recording finalized with error: ${recordEvent.error} (code: ${recordEvent.cause})")
                            onError("Recording error: ${recordEvent.error}")
                        } else {
                            AppLogger.logVideo(
                                "Recording finalized successfully - " +
                                "Duration: ${_recordingDuration.value}ms, " +
                                "File size: ${"%.2f".format(fileSizeMB)}MB, " +
                                "Path: ${outputFile.absolutePath}"
                            )
                        }
                        _isRecording.value = false
                        _recordingDuration.value = 0L
                    }

                    is VideoRecordEvent.Status -> {
                        val duration = System.currentTimeMillis() - recordingStartTime
                        _recordingDuration.value = duration
                        if (duration % 5000 < 100) { // Log every ~5 seconds
                            AppLogger.logVideo("Recording in progress - Duration: ${duration}ms")
                        }
                    }
                }
            }
    }

    /**
     * Stops video recording
     */
    fun stopRecording() {
        AppLogger.logVideo("Stopping video recording")
        recording?.stop()
        recording = null
    }

    /**
     * Pauses the image analyzer
     */
    fun pauseAnalysis() {
        AppLogger.logVideo("Pausing image analysis")
        imageAnalysis?.clearAnalyzer()
    }

    /**
     * Resumes the image analyzer
     */
    fun resumeAnalysis(analyzer: ImageAnalysis.Analyzer) {
        AppLogger.logVideo("Resuming image analysis")
        imageAnalysis?.setAnalyzer(mainExecutor, analyzer)
    }

    /**
     * Releases camera resources
     */
    fun shutdown() {
        AppLogger.logVideo("Shutting down camera controller and releasing resources")
        recording?.stop()
        cameraProvider?.unbindAll()
        cameraProvider = null
        videoCapture = null
        imageAnalysis = null
    }
}
