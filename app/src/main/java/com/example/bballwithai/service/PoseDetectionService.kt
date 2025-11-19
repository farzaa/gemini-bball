package com.example.bballwithai.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.bballwithai.utils.AppLogger

/**
 * Service for real-time pose detection using MediaPipe
 */
class PoseDetectionService(private val context: Context) {

    private var poseLandmarker: PoseLandmarker? = null
    private val _poseResults = MutableStateFlow<PoseLandmarkerResult?>(null)
    val poseResults: StateFlow<PoseLandmarkerResult?> = _poseResults.asStateFlow()

    init {
        setupPoseLandmarker()
    }

    private fun setupPoseLandmarker() {
        AppLogger.logPoseDetection("Setting up PoseLandmarker with GPU delegate")

        val baseOptions = BaseOptions.builder()
            .setDelegate(Delegate.GPU)
            .setModelAssetPath("pose_landmarker_lite.task")
            .build()

        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.VIDEO)
            .setMinPoseDetectionConfidence(0.5f)
            .setMinPosePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setNumPoses(1)
            .build()

        try {
            poseLandmarker = PoseLandmarker.createFromOptions(context, options)
            AppLogger.logPoseDetection("PoseLandmarker initialized successfully - Model: pose_landmarker_lite.task, Min confidence: 0.5")
        } catch (e: Exception) {
            AppLogger.logPoseError("Failed to initialize PoseLandmarker", e)
            e.printStackTrace()
        }
    }

    /**
     * Detects pose from an image frame
     */
    fun detectPose(bitmap: Bitmap, timestampMs: Long): PoseLandmarkerResult? {
        val startTime = System.currentTimeMillis()
        val mpImage = BitmapImageBuilder(bitmap).build()

        return poseLandmarker?.detectForVideo(mpImage, timestampMs)?.also { result ->
            val processingTime = System.currentTimeMillis() - startTime
            val landmarkCount = result.landmarks().firstOrNull()?.size ?: 0

            // Calculate average confidence
            val avgConfidence = result.landmarks().firstOrNull()?.let { landmarks ->
                landmarks.map { it.presence().getOrNull(0) ?: 0f }.average().toFloat()
            } ?: 0f

            AppLogger.logFrameProcessing(
                "Pose detected - Landmarks: $landmarkCount, " +
                "Avg confidence: ${"%.2f".format(avgConfidence)}, " +
                "Processing time: ${processingTime}ms, " +
                "Timestamp: ${timestampMs}ms"
            )

            _poseResults.value = result
        }
    }

    /**
     * Detects pose from ImageProxy (CameraX)
     */
    fun detectPose(imageProxy: ImageProxy, timestampMs: Long): PoseLandmarkerResult? {
        val bitmap = imageProxyToBitmap(imageProxy)
        return detectPose(bitmap, timestampMs)
    }

    /**
     * Gets specific landmark coordinates (normalized 0-1)
     */
    fun getLandmark(result: PoseLandmarkerResult?, landmarkIndex: Int): Pair<Float, Float>? {
        val landmarks = result?.landmarks()?.firstOrNull() ?: return null
        if (landmarkIndex >= landmarks.size) return null
        val landmark = landmarks[landmarkIndex]
        return Pair(landmark.x(), landmark.y())
    }

    /**
     * Gets key body landmarks for shot analysis
     */
    fun getKeyLandmarks(result: PoseLandmarkerResult?): ShootingLandmarks? {
        if (result == null) {
            AppLogger.logPoseError("getKeyLandmarks called with null result")
            return null
        }
        val landmarks = result.landmarks().firstOrNull()
        if (landmarks == null) {
            AppLogger.logPoseError("No landmarks found in pose result")
            return null
        }

        val shootingLandmarks = ShootingLandmarks(
            nose = getLandmarkCoords(landmarks, 0),
            leftShoulder = getLandmarkCoords(landmarks, 11),
            rightShoulder = getLandmarkCoords(landmarks, 12),
            leftElbow = getLandmarkCoords(landmarks, 13),
            rightElbow = getLandmarkCoords(landmarks, 14),
            leftWrist = getLandmarkCoords(landmarks, 15),
            rightWrist = getLandmarkCoords(landmarks, 16),
            leftHip = getLandmarkCoords(landmarks, 23),
            rightHip = getLandmarkCoords(landmarks, 24),
            leftKnee = getLandmarkCoords(landmarks, 25),
            rightKnee = getLandmarkCoords(landmarks, 26),
            leftAnkle = getLandmarkCoords(landmarks, 27),
            rightAnkle = getLandmarkCoords(landmarks, 28)
        )

        AppLogger.logPoseDetection(
            "Extracted key landmarks - Shooting hand: ${shootingLandmarks.getShootingHand()}"
        )

        return shootingLandmarks
    }

    private fun getLandmarkCoords(
        landmarks: List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>,
        index: Int
    ): Point3D? {
        if (index >= landmarks.size) return null
        val landmark = landmarks[index]
        return Point3D(landmark.x(), landmark.y(), landmark.z())
    }

    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val buffer = imageProxy.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

        // Rotate bitmap to match orientation
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        return rotateBitmap(bitmap, rotationDegrees.toFloat())
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix()
        matrix.postRotate(degrees)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun close() {
        AppLogger.logPoseDetection("Closing PoseLandmarker and releasing resources")
        poseLandmarker?.close()
        poseLandmarker = null
    }
}

/**
 * Key body landmarks for shooting analysis
 */
data class ShootingLandmarks(
    val nose: Point3D?,
    val leftShoulder: Point3D?,
    val rightShoulder: Point3D?,
    val leftElbow: Point3D?,
    val rightElbow: Point3D?,
    val leftWrist: Point3D?,
    val rightWrist: Point3D?,
    val leftHip: Point3D?,
    val rightHip: Point3D?,
    val leftKnee: Point3D?,
    val rightKnee: Point3D?,
    val leftAnkle: Point3D?,
    val rightAnkle: Point3D?
) {
    /**
     * Determines which hand is likely the shooting hand (higher wrist position)
     */
    fun getShootingHand(): Hand {
        val leftWristY = leftWrist?.y ?: 1f
        val rightWristY = rightWrist?.y ?: 1f
        return if (leftWristY < rightWristY) Hand.LEFT else Hand.RIGHT
    }

    /**
     * Gets the shooting arm landmarks (shoulder, elbow, wrist)
     */
    fun getShootingArmLandmarks(): Triple<Point3D?, Point3D?, Point3D?>? {
        return when (getShootingHand()) {
            Hand.LEFT -> Triple(leftShoulder, leftElbow, leftWrist)
            Hand.RIGHT -> Triple(rightShoulder, rightElbow, rightWrist)
        }
    }
}

enum class Hand {
    LEFT, RIGHT
}

/**
 * 3D point with normalized coordinates
 */
data class Point3D(
    val x: Float,
    val y: Float,
    val z: Float
)
