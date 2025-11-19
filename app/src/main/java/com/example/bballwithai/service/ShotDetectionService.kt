package com.example.bballwithai.service

import com.example.bballwithai.service.Point3D
import com.example.bballwithai.service.ShootingLandmarks
import com.example.bballwithai.utils.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Shot phases during a basketball shot
 */
enum class ShotPhase {
    IDLE,           // No shot in progress
    STANCE,         // Player is standing, ready to shoot
    CROUCH,         // Player is crouching down (loading)
    RELEASE,        // Player is extending up and releasing
    FOLLOW_THROUGH, // After release, following through
    LANDING         // Landing after shot
}

/**
 * Service to detect shooting motion from pose landmarks
 */
class ShotDetectionService {

    private val _currentPhase = MutableStateFlow(ShotPhase.IDLE)
    val currentPhase: StateFlow<ShotPhase> = _currentPhase.asStateFlow()

    private val _shotDetected = MutableStateFlow<ShotEvent?>(null)
    val shotDetected: StateFlow<ShotEvent?> = _shotDetected.asStateFlow()

    private val landmarkHistory = mutableListOf<ShootingLandmarks>()
    private val maxHistorySize = 90 // 3 seconds at 30fps

    private var phaseStartTime = 0L
    private var shotStartTime = 0L
    private val minPhaseDurationMs = 100 // Minimum time in a phase

    // Thresholds for shot detection
    private var baselineWristHeight: Float? = null
    private var baselineHipHeight: Float? = null
    private val crouchThreshold = 0.05f // How much knees bend
    private val releaseThreshold = 0.15f // How high wrists go
    private val minShotDuration = 500L // Minimum shot duration ms
    private val maxShotDuration = 3000L // Maximum shot duration ms

    /**
     * Processes new pose landmarks and updates shot phase
     */
    fun processLandmarks(landmarks: ShootingLandmarks, timestampMs: Long) {
        // Add to history
        landmarkHistory.add(landmarks)
        if (landmarkHistory.size > maxHistorySize) {
            landmarkHistory.removeAt(0)
        }

        // Establish baseline when idle
        if (_currentPhase.value == ShotPhase.IDLE && landmarkHistory.size > 30) {
            updateBaseline()
        }

        // Detect phase transitions
        detectPhaseTransition(landmarks, timestampMs)
    }

    private fun updateBaseline() {
        // Calculate average wrist and hip heights when idle
        val recentLandmarks = landmarkHistory.takeLast(30)

        baselineWristHeight = recentLandmarks.mapNotNull {
            val armLandmarks = it.getShootingArmLandmarks()
            armLandmarks?.third?.y
        }.average().toFloat()

        baselineHipHeight = recentLandmarks.mapNotNull {
            val leftHip = it.leftHip?.y
            val rightHip = it.rightHip?.y
            if (leftHip != null && rightHip != null) (leftHip + rightHip) / 2f else null
        }.average().toFloat()

        AppLogger.logShotDetection(
            "Baseline updated - Wrist height: ${"%.3f".format(baselineWristHeight)}, " +
            "Hip height: ${"%.3f".format(baselineHipHeight)}"
        )
    }

    private fun detectPhaseTransition(landmarks: ShootingLandmarks, timestampMs: Long) {
        val currentPhase = _currentPhase.value
        val timeSincePhaseStart = timestampMs - phaseStartTime

        // Must spend minimum time in each phase
        if (timeSincePhaseStart < minPhaseDurationMs) return

        when (currentPhase) {
            ShotPhase.IDLE -> {
                if (detectStancePhase(landmarks)) {
                    transitionToPhase(ShotPhase.STANCE, timestampMs)
                    shotStartTime = timestampMs
                }
            }

            ShotPhase.STANCE -> {
                if (detectCrouchPhase(landmarks)) {
                    transitionToPhase(ShotPhase.CROUCH, timestampMs)
                } else if (timeSincePhaseStart > 2000) {
                    // Timeout - back to idle
                    transitionToPhase(ShotPhase.IDLE, timestampMs)
                }
            }

            ShotPhase.CROUCH -> {
                if (detectReleasePhase(landmarks)) {
                    transitionToPhase(ShotPhase.RELEASE, timestampMs)
                } else if (timeSincePhaseStart > 2000) {
                    transitionToPhase(ShotPhase.IDLE, timestampMs)
                }
            }

            ShotPhase.RELEASE -> {
                if (detectFollowThroughPhase(landmarks)) {
                    transitionToPhase(ShotPhase.FOLLOW_THROUGH, timestampMs)
                }
            }

            ShotPhase.FOLLOW_THROUGH -> {
                if (detectLandingPhase(landmarks)) {
                    transitionToPhase(ShotPhase.LANDING, timestampMs)
                }
            }

            ShotPhase.LANDING -> {
                // Complete shot detection
                val shotDuration = timestampMs - shotStartTime
                if (shotDuration in minShotDuration..maxShotDuration) {
                    AppLogger.logShotDetection(
                        "Shot completed! Duration: ${shotDuration}ms " +
                        "(${shotStartTime}ms -> ${timestampMs}ms)"
                    )
                    _shotDetected.value = ShotEvent(
                        timestampMs = timestampMs,
                        duration = shotDuration,
                        keyFrames = extractKeyFrames()
                    )
                } else {
                    AppLogger.logShotError(
                        "Shot rejected - invalid duration: ${shotDuration}ms " +
                        "(valid range: ${minShotDuration}-${maxShotDuration}ms)"
                    )
                }
                transitionToPhase(ShotPhase.IDLE, timestampMs)
            }
        }
    }

    private fun detectStancePhase(landmarks: ShootingLandmarks): Boolean {
        // Detect when player raises arms (wrists above hips)
        val armLandmarks = landmarks.getShootingArmLandmarks() ?: return false
        val wrist = armLandmarks.third ?: return false
        val shoulder = armLandmarks.first ?: return false

        // Check if wrist is above waist level
        val hipHeight = ((landmarks.leftHip?.y ?: 0.5f) + (landmarks.rightHip?.y ?: 0.5f)) / 2f
        return wrist.y < hipHeight && wrist.y < shoulder.y
    }

    private fun detectCrouchPhase(landmarks: ShootingLandmarks): Boolean {
        // Detect knee bend (hip moves down relative to ankles)
        val baseHip = baselineHipHeight ?: return false
        val currentHip = ((landmarks.leftHip?.y ?: 0.5f) + (landmarks.rightHip?.y ?: 0.5f)) / 2f
        val hipDrop = currentHip - baseHip

        // Hip goes down (y increases in normalized coords)
        val detected = currentHip > baseHip + crouchThreshold
        if (detected) {
            AppLogger.logShotDetection(
                "Crouch detected - Hip drop: ${"%.3f".format(hipDrop)}, " +
                "Threshold: $crouchThreshold"
            )
        }
        return detected
    }

    private fun detectReleasePhase(landmarks: ShootingLandmarks): Boolean {
        // Detect upward extension (wrists move up significantly)
        val baseWrist = baselineWristHeight ?: return false
        val armLandmarks = landmarks.getShootingArmLandmarks() ?: return false
        val currentWrist = armLandmarks.third?.y ?: return false

        // Check if wrist is above head/nose
        val noseY = landmarks.nose?.y ?: 0.3f
        val wristRise = baseWrist - currentWrist

        // Wrist goes up (y decreases) above baseline and above nose
        val detected = currentWrist < baseWrist - releaseThreshold && currentWrist < noseY
        if (detected) {
            AppLogger.logShotDetection(
                "Release detected - Wrist rise: ${"%.3f".format(wristRise)}, " +
                "Above nose: ${currentWrist < noseY}, Threshold: $releaseThreshold"
            )
        }
        return detected
    }

    private fun detectFollowThroughPhase(landmarks: ShootingLandmarks): Boolean {
        // Detect arm extension at peak
        val armLandmarks = landmarks.getShootingArmLandmarks() ?: return false
        val shoulder = armLandmarks.first ?: return false
        val elbow = armLandmarks.second ?: return false
        val wrist = armLandmarks.third ?: return false

        // Check arm is extended (angle close to 180°)
        val armAngle = calculateAngle(shoulder, elbow, wrist)
        return armAngle > 150 // Nearly straight arm
    }

    private fun detectLandingPhase(landmarks: ShootingLandmarks): Boolean {
        // Detect landing (hip height returns to baseline or lower)
        val baseHip = baselineHipHeight ?: return false
        val currentHip = ((landmarks.leftHip?.y ?: 0.5f) + (landmarks.rightHip?.y ?: 0.5f)) / 2f

        return abs(currentHip - baseHip) < crouchThreshold * 0.5f
    }

    private fun transitionToPhase(newPhase: ShotPhase, timestampMs: Long) {
        val previousPhase = _currentPhase.value
        val phaseDuration = if (phaseStartTime > 0) timestampMs - phaseStartTime else 0L

        AppLogger.logShotDetection(
            "Phase transition: $previousPhase -> $newPhase (duration: ${phaseDuration}ms, timestamp: ${timestampMs}ms)"
        )

        _currentPhase.value = newPhase
        phaseStartTime = timestampMs
    }

    private fun extractKeyFrames(): KeyFrames {
        // Extract landmarks at key moments
        val stanceFrame = findFrameAtPhase(ShotPhase.STANCE)
        val crouchFrame = findFrameAtPhase(ShotPhase.CROUCH)
        val releaseFrame = findFrameAtPhase(ShotPhase.RELEASE)
        val landingFrame = findFrameAtPhase(ShotPhase.LANDING)

        return KeyFrames(
            stance = stanceFrame,
            crouch = crouchFrame,
            release = releaseFrame,
            landing = landingFrame
        )
    }

    private fun findFrameAtPhase(phase: ShotPhase): ShootingLandmarks? {
        // This is simplified - in production, track phase transitions
        return landmarkHistory.lastOrNull()
    }

    private fun calculateAngle(p1: Point3D, p2: Point3D, p3: Point3D): Float {
        // Calculate angle at p2
        val v1x = p1.x - p2.x
        val v1y = p1.y - p2.y
        val v2x = p3.x - p2.x
        val v2y = p3.y - p2.y

        val dot = v1x * v2x + v1y * v2y
        val mag1 = sqrt(v1x * v1x + v1y * v1y)
        val mag2 = sqrt(v2x * v2x + v2y * v2y)

        val cosAngle = dot / (mag1 * mag2)
        return Math.toDegrees(kotlin.math.acos(cosAngle.coerceIn(-1f, 1f)).toDouble()).toFloat()
    }

    fun reset() {
        AppLogger.logShotDetection("Resetting shot detection service")
        _currentPhase.value = ShotPhase.IDLE
        _shotDetected.value = null
        landmarkHistory.clear()
        baselineWristHeight = null
        baselineHipHeight = null
    }

    fun clearShotEvent() {
        AppLogger.logShotDetection("Clearing shot event")
        _shotDetected.value = null
    }
}

/**
 * Event emitted when a shot is detected
 */
data class ShotEvent(
    val timestampMs: Long,
    val duration: Long,
    val keyFrames: KeyFrames
)

/**
 * Key frames during the shot
 */
data class KeyFrames(
    val stance: ShootingLandmarks?,
    val crouch: ShootingLandmarks?,
    val release: ShootingLandmarks?,
    val landing: ShootingLandmarks?
)
