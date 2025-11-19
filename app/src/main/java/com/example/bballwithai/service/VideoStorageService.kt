package com.example.bballwithai.service

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.bballwithai.utils.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Service for managing video storage locally
 */
class VideoStorageService(private val context: Context) {

    private val videosDir: File by lazy {
        File(context.filesDir, "basketball_videos").apply {
            if (!exists()) {
                mkdirs()
                AppLogger.logVideo("Created videos directory: $absolutePath")
            }
        }
    }

    private val thumbnailsDir: File by lazy {
        File(context.filesDir, "thumbnails").apply {
            if (!exists()) {
                mkdirs()
                AppLogger.logVideo("Created thumbnails directory: $absolutePath")
            }
        }
    }

    private val clipsDir: File by lazy {
        File(context.filesDir, "shot_clips").apply {
            if (!exists()) {
                mkdirs()
                AppLogger.logVideo("Created clips directory: $absolutePath")
            }
        }
    }

    /**
     * Creates a new video file for recording
     */
    fun createVideoFile(sessionId: Long): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "session_${sessionId}_$timestamp.mp4"
        val file = File(videosDir, filename)
        AppLogger.logVideo("Created video file path for session $sessionId: ${file.absolutePath}")
        return file
    }

    /**
     * Creates a shot clip file
     */
    fun createShotClipFile(sessionId: Long, shotId: Long): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "shot_${sessionId}_${shotId}_$timestamp.mp4"
        val file = File(clipsDir, filename)
        AppLogger.logVideo("Created shot clip file path: ${file.absolutePath}")
        return file
    }

    /**
     * Saves a video from URI to local storage
     */
    suspend fun saveVideo(sourceUri: Uri, destFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            AppLogger.logVideo("Saving video from URI: $sourceUri to ${destFile.absolutePath}")
            val startTime = System.currentTimeMillis()

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            val duration = System.currentTimeMillis() - startTime
            val fileSizeMB = destFile.length() / (1024f * 1024f)
            AppLogger.logVideo("Video saved successfully - Size: ${"%.2f".format(fileSizeMB)}MB, Time: ${duration}ms")
            true
        } catch (e: Exception) {
            AppLogger.logVideoError("Failed to save video from URI", e)
            e.printStackTrace()
            false
        }
    }

    /**
     * Extracts a thumbnail from video at specific timestamp
     */
    suspend fun extractThumbnail(
        videoPath: String,
        timestampMs: Long
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoPath)
            retriever.getFrameAtTime(
                timestampMs * 1000, // Convert to microseconds
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            retriever.release()
        }
    }

    /**
     * Saves a thumbnail image
     */
    suspend fun saveThumbnail(
        bitmap: Bitmap,
        sessionId: Long
    ): String? = withContext(Dispatchers.IO) {
        try {
            val filename = "thumb_${sessionId}.jpg"
            val file = File(thumbnailsDir, filename)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Extracts frames from video at specified timestamps
     */
    suspend fun extractFrames(
        videoPath: String,
        timestampsMs: List<Long>
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        AppLogger.logVideo("Extracting ${timestampsMs.size} frames from video: $videoPath")
        val startTime = System.currentTimeMillis()
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()

        try {
            retriever.setDataSource(videoPath)
            timestampsMs.forEach { timestampMs ->
                retriever.getFrameAtTime(
                    timestampMs * 1000,
                    MediaMetadataRetriever.OPTION_CLOSEST
                )?.let { frame ->
                    frames.add(frame)
                }
            }
            val duration = System.currentTimeMillis() - startTime
            AppLogger.logVideo("Extracted ${frames.size}/${timestampsMs.size} frames in ${duration}ms")
        } catch (e: Exception) {
            AppLogger.logVideoError("Failed to extract frames from video", e)
            e.printStackTrace()
        } finally {
            retriever.release()
        }

        frames
    }

    /**
     * Gets video duration in milliseconds
     */
    suspend fun getVideoDuration(videoPath: String): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoPath)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            duration?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            e.printStackTrace()
            0L
        } finally {
            retriever.release()
        }
    }

    /**
     * Deletes a video file
     */
    suspend fun deleteVideo(videoPath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            File(videoPath).delete()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Deletes all videos for a session
     */
    suspend fun deleteSessionVideos(sessionId: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            AppLogger.logVideo("Deleting all videos for session $sessionId")
            var deletedCount = 0

            videosDir.listFiles()?.forEach { file ->
                if (file.name.contains("session_$sessionId")) {
                    file.delete()
                    deletedCount++
                }
            }

            clipsDir.listFiles()?.forEach { file ->
                if (file.name.contains("_${sessionId}_")) {
                    file.delete()
                    deletedCount++
                }
            }

            thumbnailsDir.listFiles()?.forEach { file ->
                if (file.name.contains("thumb_$sessionId")) {
                    file.delete()
                    deletedCount++
                }
            }
            AppLogger.logVideo("Deleted $deletedCount files for session $sessionId")
            true
        } catch (e: Exception) {
            AppLogger.logVideoError("Failed to delete session videos", e)
            e.printStackTrace()
            false
        }
    }

    /**
     * Gets total storage used by videos (in bytes)
     */
    suspend fun getTotalStorageUsed(): Long = withContext(Dispatchers.IO) {
        var total = 0L
        var fileCount = 0

        videosDir.listFiles()?.forEach { file ->
            total += file.length()
            fileCount++
        }
        clipsDir.listFiles()?.forEach { file ->
            total += file.length()
            fileCount++
        }
        thumbnailsDir.listFiles()?.forEach { file ->
            total += file.length()
            fileCount++
        }

        val totalMB = total / (1024f * 1024f)
        AppLogger.logVideo("Total storage used: ${"%.2f".format(totalMB)}MB across $fileCount files")
        total
    }

    /**
     * Clears old videos to free up space (keeps last N sessions)
     */
    suspend fun cleanupOldVideos(keepRecentSessions: Int = 10): Boolean = withContext(Dispatchers.IO) {
        try {
            // Get all session video files sorted by date
            val sessionFiles = videosDir.listFiles()
                ?.filter { it.name.startsWith("session_") }
                ?.sortedByDescending { it.lastModified() }
                ?: return@withContext false

            // Delete old session videos
            sessionFiles.drop(keepRecentSessions).forEach { file ->
                file.delete()
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
