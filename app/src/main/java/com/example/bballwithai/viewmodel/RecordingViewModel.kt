package com.example.bballwithai.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bballwithai.data.entity.Session
import com.example.bballwithai.data.entity.Shot
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType
import com.example.bballwithai.data.repository.BasketballRepository
import com.example.bballwithai.service.*
import com.example.bballwithai.utils.AppLogger
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

data class RecordingUiState(
    val isRecording: Boolean = false,
    val shotsMade: Int = 0,
    val shotsMissed: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastShotResult: ShotResult? = null,
    val lastShotFeedback: String? = null,
    val currentPhase: ShotPhase = ShotPhase.IDLE,
    val sessionId: Long? = null,
    val recordingDuration: Long = 0,
    val isProcessingVideo: Boolean = false,
    val processingMessage: String? = null
)

class RecordingViewModel(
    application: Application,
    private val repository: BasketballRepository,
    private val geminiApiKey: String
) : AndroidViewModel(application) {

    private val poseDetectionService = PoseDetectionService(application)
    private val shotDetectionService = ShotDetectionService()
    private val geminiService = GeminiService(geminiApiKey)
    private val videoStorageService = VideoStorageService(application)

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private var currentSession: Session? = null
    private var videoFile: File? = null
    private val frameBuffer = mutableListOf<Bitmap>()
    private val maxFrameBuffer = 90 // 3 seconds at 30fps

    init {
        observeShotDetection()
    }

    private fun observeShotDetection() {
        viewModelScope.launch {
            shotDetectionService.shotDetected.collect { shotEvent ->
                shotEvent?.let {
                    handleShotDetected(it)
                }
            }
        }

        viewModelScope.launch {
            shotDetectionService.currentPhase.collect { phase ->
                _uiState.update { it.copy(currentPhase = phase) }
            }
        }
    }

    fun startSession() {
        viewModelScope.launch {
            AppLogger.logSession("Starting new session")
            val session = Session(
                startTime = System.currentTimeMillis()
            )
            val sessionId = repository.insertSession(session)
            currentSession = session.copy(id = sessionId)
            videoFile = videoStorageService.createVideoFile(sessionId)

            AppLogger.logSession(
                "Session started - ID: $sessionId, Video: ${videoFile?.absolutePath}"
            )

            _uiState.update {
                it.copy(
                    isRecording = true,
                    sessionId = sessionId,
                    shotsMade = 0,
                    shotsMissed = 0,
                    currentStreak = 0
                )
            }
        }
    }

    fun endSession() {
        viewModelScope.launch {
            val sessionId = currentSession?.id
            AppLogger.logSession("Ending session $sessionId")

            currentSession?.let { session ->
                val duration = System.currentTimeMillis() - session.startTime
                val updatedSession = session.copy(
                    endTime = System.currentTimeMillis(),
                    totalShots = _uiState.value.shotsMade + _uiState.value.shotsMissed,
                    shotsMade = _uiState.value.shotsMade,
                    shotsMissed = _uiState.value.shotsMissed,
                    longestStreak = _uiState.value.longestStreak,
                    videoPath = videoFile?.absolutePath
                )
                repository.updateSession(updatedSession)

                AppLogger.logSession(
                    "Session $sessionId ended - Duration: ${duration}ms, " +
                    "Made: ${_uiState.value.shotsMade}, Missed: ${_uiState.value.shotsMissed}, " +
                    "Streak: ${_uiState.value.longestStreak}"
                )
            }

            _uiState.update {
                it.copy(
                    isRecording = false,
                    sessionId = null
                )
            }

            currentSession = null
            videoFile = null
            frameBuffer.clear()
            shotDetectionService.reset()
        }
    }

    /**
     * Process an uploaded video file from user's device
     */
    fun processUploadedVideo(videoUri: android.net.Uri) {
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isProcessingVideo = true,
                        processingMessage = "Copying video..."
                    )
                }

                // Create a new session for the uploaded video
                val session = Session(
                    startTime = System.currentTimeMillis()
                )
                val sessionId = repository.insertSession(session)
                currentSession = session.copy(id = sessionId)

                // Copy video to app storage
                val videoFile = videoStorageService.createVideoFile(sessionId)
                val copySuccess = videoStorageService.saveVideo(videoUri, videoFile)

                if (!copySuccess) {
                    throw Exception("Failed to copy video file")
                }

                _uiState.update {
                    it.copy(
                        processingMessage = "Analyzing video...",
                        sessionId = sessionId
                    )
                }

                // Get video duration
                val durationMs = videoStorageService.getVideoDuration(videoFile.absolutePath)

                // Extract frames evenly throughout the video (sample at 2 fps)
                val frameInterval = 500L // 500ms = 2 frames per second
                val numFrames = (durationMs / frameInterval).toInt().coerceAtMost(60) // Max 60 frames (30 seconds)
                val timestamps = (0 until numFrames).map { it * frameInterval }

                _uiState.update {
                    it.copy(processingMessage = "Extracting frames...")
                }

                val frames = videoStorageService.extractFrames(
                    videoPath = videoFile.absolutePath,
                    timestampsMs = timestamps
                )

                if (frames.isEmpty()) {
                    throw Exception("Failed to extract frames from video")
                }

                _uiState.update {
                    it.copy(processingMessage = "Sending to AI for analysis...")
                }

                // Analyze video with Gemini
                geminiService.analyzeUploadedVideo(frames, durationMs).onSuccess { shotAnalyses ->
                    // Save each detected shot to the database
                    var shotsMade = 0
                    var shotsMissed = 0
                    var currentStreak = 0
                    var longestStreak = 0

                    shotAnalyses.forEach { analysis ->
                        val shot = Shot(
                            sessionId = sessionId,
                            timestamp = System.currentTimeMillis(),
                            result = analysis.result,
                            shotType = analysis.shotType,
                            feedback = analysis.feedback,
                            formMetrics = analysis.formMetrics,
                            difficulty = analysis.difficulty,
                            consecutiveMakes = if (analysis.result == ShotResult.MADE) {
                                currentStreak + 1
                            } else 0,
                            analyzed = true
                        )

                        repository.insertShot(shot)

                        // Update stats
                        if (analysis.result == ShotResult.MADE) {
                            shotsMade++
                            currentStreak++
                            longestStreak = maxOf(longestStreak, currentStreak)
                        } else {
                            shotsMissed++
                            currentStreak = 0
                        }
                    }

                    // Update session with final stats
                    val updatedSession = session.copy(
                        id = sessionId,
                        endTime = System.currentTimeMillis(),
                        totalShots = shotsMade + shotsMissed,
                        shotsMade = shotsMade,
                        shotsMissed = shotsMissed,
                        longestStreak = longestStreak,
                        videoPath = videoFile.absolutePath
                    )
                    repository.updateSession(updatedSession)

                    _uiState.update {
                        it.copy(
                            isProcessingVideo = false,
                            processingMessage = null,
                            shotsMade = shotsMade,
                            shotsMissed = shotsMissed,
                            longestStreak = longestStreak,
                            lastShotFeedback = if (shotAnalyses.isNotEmpty()) {
                                "Video analysis complete! Found ${shotAnalyses.size} shot(s). ${shotsMade} made, ${shotsMissed} missed."
                            } else {
                                "No shots detected in the video."
                            }
                        )
                    }

                    currentSession = null
                    this@RecordingViewModel.videoFile = null

                }.onFailure { error ->
                    throw error
                }

            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update {
                    it.copy(
                        isProcessingVideo = false,
                        processingMessage = null,
                        lastShotFeedback = "Error processing video: ${e.message}"
                    )
                }

                // Clean up session if it was created
                currentSession?.let { session ->
                    repository.deleteSession(session.id)
                }
                currentSession = null
            }
        }
    }

    private fun handleShotDetected(shotEvent: ShotEvent) {
        viewModelScope.launch {
            val sessionId = currentSession?.id ?: return@launch

            AppLogger.logShotDetection(
                "Shot detected - Duration: ${shotEvent.duration}ms, Frame buffer: ${frameBuffer.size} frames"
            )

            // Analyze shot with Gemini using buffered frames
            val frames = frameBuffer.takeLast(30) // Last second of frames
            val sessionStats = SessionStats(
                shotsMade = _uiState.value.shotsMade,
                shotsMissed = _uiState.value.shotsMissed,
                totalShots = _uiState.value.shotsMade + _uiState.value.shotsMissed,
                percentage = calculatePercentage(),
                currentStreak = _uiState.value.currentStreak
            )

            AppLogger.logGemini("Sending ${frames.size} frames to Gemini for analysis")

            geminiService.analyzeShotFromFrames(frames, sessionStats).onSuccess { analysis ->
                val shot = Shot(
                    sessionId = sessionId,
                    timestamp = System.currentTimeMillis(),
                    result = analysis.result,
                    shotType = analysis.shotType,
                    feedback = analysis.feedback,
                    formMetrics = analysis.formMetrics,
                    difficulty = analysis.difficulty,
                    consecutiveMakes = if (analysis.result == ShotResult.MADE) {
                        _uiState.value.currentStreak + 1
                    } else 0,
                    analyzed = true
                )

                AppLogger.logStats(
                    "Shot saved - Result: ${analysis.result}, Type: ${analysis.shotType}, " +
                    "Difficulty: ${analysis.difficulty}"
                )
                repository.insertShot(shot)
                updateStatsAfterShot(shot)
            }.onFailure { error ->
                AppLogger.logGeminiError("Gemini analysis failed, using fallback", error as? Throwable)
                // Fallback: simple local detection
                val shot = Shot(
                    sessionId = sessionId,
                    timestamp = System.currentTimeMillis(),
                    result = ShotResult.MADE, // Default assumption
                    shotType = ShotType.MID_RANGE,
                    analyzed = false
                )
                repository.insertShot(shot)
                updateStatsAfterShot(shot)
            }

            shotDetectionService.clearShotEvent()
        }
    }

    private fun updateStatsAfterShot(shot: Shot) {
        val currentState = _uiState.value

        val newStreak = if (shot.result == ShotResult.MADE) {
            currentState.currentStreak + 1
        } else {
            0
        }

        val newLongestStreak = maxOf(newStreak, currentState.longestStreak)

        // Trigger haptic feedback
        com.example.bballwithai.utils.HapticFeedback.shotDetected(
            getApplication(),
            shot.result == ShotResult.MADE
        )

        _uiState.update {
            it.copy(
                shotsMade = if (shot.result == ShotResult.MADE) it.shotsMade + 1 else it.shotsMade,
                shotsMissed = if (shot.result == ShotResult.MISSED) it.shotsMissed + 1 else it.shotsMissed,
                currentStreak = newStreak,
                longestStreak = newLongestStreak,
                lastShotResult = shot.result,
                lastShotFeedback = shot.feedback
            )
        }

        val totalShots = _uiState.value.shotsMade + _uiState.value.shotsMissed
        val percentage = if (totalShots > 0) (_uiState.value.shotsMade.toFloat() / totalShots) * 100 else 0f
        AppLogger.logStats(
            "Stats updated - Made: ${_uiState.value.shotsMade}, Missed: ${_uiState.value.shotsMissed}, " +
            "Percentage: ${"%.1f".format(percentage)}%, Streak: $newStreak/$newLongestStreak"
        )
    }

    private fun calculatePercentage(): Float {
        val total = _uiState.value.shotsMade + _uiState.value.shotsMissed
        return if (total > 0) {
            (_uiState.value.shotsMade.toFloat() / total.toFloat()) * 100f
        } else 0f
    }

    val imageAnalyzer = ImageAnalysis.Analyzer { imageProxy ->
        processFrame(imageProxy)
        imageProxy.close()
    }

    private fun processFrame(imageProxy: ImageProxy) {
        val bitmap = imageProxyToBitmap(imageProxy)

        // Add to frame buffer
        frameBuffer.add(bitmap)
        if (frameBuffer.size > maxFrameBuffer) {
            frameBuffer.removeAt(0)
        }

        // Detect pose
        val timestampMs = System.currentTimeMillis()
        val poseResult = poseDetectionService.detectPose(bitmap, timestampMs)

        // Get shooting landmarks
        val landmarks = poseDetectionService.getKeyLandmarks(poseResult)
        landmarks?.let {
            shotDetectionService.processLandmarks(it, timestampMs)
        }
    }

    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val buffer = imageProxy.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    override fun onCleared() {
        super.onCleared()
        poseDetectionService.close()
    }
}
