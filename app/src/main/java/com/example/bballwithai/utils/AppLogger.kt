package com.example.bballwithai.utils

import android.util.Log

/**
 * Centralized logging utility for the Basketball AI Coach app.
 * Provides consistent, categorized logging across all components for debugging.
 */
object AppLogger {
    private const val APP_TAG = "BBallAI"

    // Enable/disable logging
    var isEnabled = true

    // Pose Detection Logging
    fun logPoseDetection(message: String) {
        if (isEnabled) Log.d("$APP_TAG:Pose", message)
    }

    fun logPoseError(message: String, error: Throwable? = null) {
        if (isEnabled) {
            if (error != null) Log.e("$APP_TAG:Pose", message, error)
            else Log.e("$APP_TAG:Pose", message)
        }
    }

    // Shot Detection Logging
    fun logShotDetection(message: String) {
        if (isEnabled) Log.d("$APP_TAG:Shot", message)
    }

    fun logShotError(message: String, error: Throwable? = null) {
        if (isEnabled) {
            if (error != null) Log.e("$APP_TAG:Shot", message, error)
            else Log.e("$APP_TAG:Shot", message)
        }
    }

    // Gemini AI Logging
    fun logGemini(message: String) {
        if (isEnabled) Log.d("$APP_TAG:Gemini", message)
    }

    fun logGeminiError(message: String, error: Throwable? = null) {
        if (isEnabled) {
            if (error != null) Log.e("$APP_TAG:Gemini", message, error)
            else Log.e("$APP_TAG:Gemini", message)
        }
    }

    // Video & Camera Logging
    fun logVideo(message: String) {
        if (isEnabled) Log.d("$APP_TAG:Video", message)
    }

    fun logVideoError(message: String, error: Throwable? = null) {
        if (isEnabled) {
            if (error != null) Log.e("$APP_TAG:Video", message, error)
            else Log.e("$APP_TAG:Video", message)
        }
    }

    // Database Logging
    fun logDatabase(message: String) {
        if (isEnabled) Log.d("$APP_TAG:DB", message)
    }

    fun logDatabaseError(message: String, error: Throwable? = null) {
        if (isEnabled) {
            if (error != null) Log.e("$APP_TAG:DB", message, error)
            else Log.e("$APP_TAG:DB", message)
        }
    }

    // Session Lifecycle Logging
    fun logSession(message: String) {
        if (isEnabled) Log.d("$APP_TAG:Session", message)
    }

    fun logSessionError(message: String, error: Throwable? = null) {
        if (isEnabled) {
            if (error != null) Log.e("$APP_TAG:Session", message, error)
            else Log.e("$APP_TAG:Session", message)
        }
    }

    // Performance Logging (timing measurements)
    fun logPerformance(message: String) {
        if (isEnabled) Log.d("$APP_TAG:Perf", message)
    }

    // General Error Logging
    fun logError(tag: String, message: String, error: Throwable? = null) {
        if (isEnabled) {
            if (error != null) Log.e("$APP_TAG:$tag", message, error)
            else Log.e("$APP_TAG:$tag", message)
        }
    }

    // General Info Logging
    fun logInfo(tag: String, message: String) {
        if (isEnabled) Log.i("$APP_TAG:$tag", message)
    }

    // Frame Processing Logging
    fun logFrameProcessing(message: String) {
        if (isEnabled) Log.v("$APP_TAG:Frame", message)
    }

    // Stats Logging
    fun logStats(message: String) {
        if (isEnabled) Log.d("$APP_TAG:Stats", message)
    }
}
