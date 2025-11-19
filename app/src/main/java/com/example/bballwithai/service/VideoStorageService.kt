package com.example.bballwithai.service

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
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
            if (!exists()) mkdirs()
        }
    }

    private val thumbnailsDir: File by lazy {
        File(context.filesDir, "thumbnails").apply {
            if (!exists()) mkdirs()
        }
    }

    private val clipsDir: File by lazy {
        File(context.filesDir, "shot_clips").apply {
            if (!exists()) mkdirs()
        }
    }

    /**
     * Creates a new video file for recording
     */
    fun createVideoFile(sessionId: Long): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "session_${sessionId}_$timestamp.mp4"
        return File(videosDir, filename)
    }

    /**
     * Creates a shot clip file
     */
    fun createShotClipFile(sessionId: Long, shotId: Long): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "shot_${sessionId}_${shotId}_$timestamp.mp4"
        return File(clipsDir, filename)
    }

    /**
     * Saves a video from URI to local storage
     */
    suspend fun saveVideo(sourceUri: Uri, destFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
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
        } catch (e: Exception) {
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
            videosDir.listFiles()?.forEach { file ->
                if (file.name.contains("session_$sessionId")) {
                    file.delete()
                }
            }

            clipsDir.listFiles()?.forEach { file ->
                if (file.name.contains("_${sessionId}_")) {
                    file.delete()
                }
            }

            thumbnailsDir.listFiles()?.forEach { file ->
                if (file.name.contains("thumb_$sessionId")) {
                    file.delete()
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Gets total storage used by videos (in bytes)
     */
    suspend fun getTotalStorageUsed(): Long = withContext(Dispatchers.IO) {
        var total = 0L
        videosDir.listFiles()?.forEach { file ->
            total += file.length()
        }
        clipsDir.listFiles()?.forEach { file ->
            total += file.length()
        }
        thumbnailsDir.listFiles()?.forEach { file ->
            total += file.length()
        }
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
