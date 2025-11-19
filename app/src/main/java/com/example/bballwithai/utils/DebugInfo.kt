package com.example.bballwithai.utils

/**
 * Data class to hold real-time debug information for visual feedback.
 * Used by RecordingScreen to display debug overlay.
 */
data class DebugInfo(
    // Pose Detection
    val poseConfidence: Float = 0f,
    val poseDetected: Boolean = false,
    val landmarksCount: Int = 0,
    val poseProcessingTime: Long = 0L, // ms

    // Shot Detection
    val currentPhase: String = "IDLE",
    val phaseStartTime: Long = 0L,
    val phaseDuration: Long = 0L, // ms
    val baselineWristHeight: Float = 0f,
    val baselineHipHeight: Float = 0f,
    val currentWristHeight: Float = 0f,
    val currentHipHeight: Float = 0f,

    // Frame Processing
    val frameCount: Long = 0L,
    val fps: Float = 0f,
    val frameBufferSize: Int = 0,

    // Gemini Analysis
    val isAnalyzing: Boolean = false,
    val analysisTime: Long = 0L, // ms
    val lastAnalysisResult: String = "",

    // Video Recording
    val isRecording: Boolean = false,
    val recordingDuration: Long = 0L, // ms
    val videoFilePath: String = "",
    val videoFileSize: Long = 0L, // bytes

    // Session Stats
    val sessionId: Long = 0L,
    val totalShots: Int = 0,
    val shotsMade: Int = 0,
    val shotsMissed: Int = 0,
    val currentStreak: Int = 0,

    // System
    val lastError: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    val accuracy: Float
        get() = if (totalShots > 0) (shotsMade.toFloat() / totalShots) * 100f else 0f

    val videoFileSizeMB: Float
        get() = videoFileSize / (1024f * 1024f)
}
