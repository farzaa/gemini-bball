package com.example.bballwithai.service

import android.graphics.Bitmap
import com.example.bballwithai.data.entity.FormMetrics
import com.example.bballwithai.data.entity.Shot
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType
import com.example.bballwithai.utils.AppLogger
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ShotAnalysis(
    val result: ShotResult,
    val shotType: ShotType,
    val feedback: String,
    val formMetrics: FormMetrics?,
    val difficulty: Int?
)

class GeminiService(private val apiKey: String) {

    private val model = GenerativeModel(
        modelName = "gemini-2.0-flash-exp",
        apiKey = apiKey
    )

    /**
     * Analyzes a shot from video frames
     */
    suspend fun analyzeShotFromFrames(
        frames: List<Bitmap>,
        sessionStats: SessionStats
    ): Result<ShotAnalysis> = withContext(Dispatchers.IO) {
        try {
            AppLogger.logGemini(
                "Starting shot analysis - Frames: ${frames.size}, " +
                "Session: ${sessionStats.shotsMade}/${sessionStats.totalShots} (${sessionStats.percentage}%)"
            )
            val startTime = System.currentTimeMillis()

            val prompt = buildShotAnalysisPrompt(sessionStats)
            val content = content {
                text(prompt)
                frames.forEach { frame ->
                    image(frame)
                }
            }

            val response = model.generateContent(content)
            val apiTime = System.currentTimeMillis() - startTime
            val analysisText = response.text ?: throw Exception("Empty response from Gemini")

            AppLogger.logGemini("Gemini API response received in ${apiTime}ms")
            AppLogger.logGemini("Raw response: ${analysisText.take(200)}${if (analysisText.length > 200) "..." else ""}")

            // Parse the response
            val analysis = parseShotAnalysis(analysisText)
            AppLogger.logGemini(
                "Analysis complete - Result: ${analysis.result}, Type: ${analysis.shotType}, " +
                "Difficulty: ${analysis.difficulty}, Total time: ${System.currentTimeMillis() - startTime}ms"
            )
            Result.success(analysis)

        } catch (e: Exception) {
            AppLogger.logGeminiError("Shot analysis failed", e)
            Result.failure(e)
        }
    }

    /**
     * Analyzes shot form from pose landmarks
     */
    suspend fun analyzeShotForm(
        frames: List<Bitmap>,
        poseLandmarks: List<List<Float>>, // List of pose landmarks per frame
        shotResult: ShotResult,
        shotType: ShotType
    ): Result<FormMetrics> = withContext(Dispatchers.IO) {
        try {
            AppLogger.logGemini(
                "Starting form analysis - Frames: ${frames.size}, " +
                "Result: $shotResult, Type: $shotType"
            )
            val startTime = System.currentTimeMillis()

            val prompt = buildFormAnalysisPrompt(shotResult, shotType, poseLandmarks)
            val content = content {
                text(prompt)
                frames.take(4).forEach { frame ->  // Send key frames only
                    image(frame)
                }
            }

            val response = model.generateContent(content)
            val apiTime = System.currentTimeMillis() - startTime
            val metricsText = response.text ?: throw Exception("Empty response from Gemini")

            AppLogger.logGemini("Form analysis response received in ${apiTime}ms")
            AppLogger.logGemini("Raw metrics: ${metricsText.take(150)}${if (metricsText.length > 150) "..." else ""}")

            val formMetrics = parseFormMetrics(metricsText)
            AppLogger.logGemini(
                "Form metrics parsed - Overall score: ${formMetrics.overallScore}, " +
                "Total time: ${System.currentTimeMillis() - startTime}ms"
            )
            Result.success(formMetrics)

        } catch (e: Exception) {
            AppLogger.logGeminiError("Form analysis failed", e)
            Result.failure(e)
        }
    }

    /**
     * Generates personalized coaching feedback
     */
    suspend fun generateCoachingFeedback(
        shot: Shot,
        recentShots: List<Shot>,
        sessionStats: SessionStats
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            AppLogger.logGemini(
                "Generating coaching feedback - Shot: ${shot.result} ${shot.shotType}, " +
                "Recent shots: ${recentShots.size}"
            )
            val startTime = System.currentTimeMillis()

            val prompt = buildCoachingPrompt(shot, recentShots, sessionStats)
            val response = model.generateContent(prompt)
            val apiTime = System.currentTimeMillis() - startTime
            val feedback = response.text ?: throw Exception("Empty response from Gemini")

            AppLogger.logGemini("Coaching feedback generated in ${apiTime}ms: ${feedback.take(100)}${if (feedback.length > 100) "..." else ""}")
            Result.success(feedback.trim())

        } catch (e: Exception) {
            AppLogger.logGeminiError("Coaching feedback generation failed", e)
            Result.failure(e)
        }
    }

    private fun buildShotAnalysisPrompt(stats: SessionStats): String {
        return """
            You are an expert basketball coach analyzing a shooting sequence. Based on the video frames provided, analyze the shot and provide:

            1. Shot result: "MADE" or "MISSED"
            2. Shot type: "LAYUP", "MID_RANGE", "THREE_POINTER", or "FREE_THROW"
            3. Brief coaching feedback (1-2 sentences, Jordan-style - direct and constructive)
            4. Shot difficulty (0-100, where 100 is extremely difficult)

            Current session stats:
            - Shots Made: ${stats.shotsMade}
            - Shots Missed: ${stats.shotsMissed}
            - Shooting %: ${stats.percentage}%

            Format your response EXACTLY as:
            RESULT: [MADE/MISSED]
            SHOT_TYPE: [LAYUP/MID_RANGE/THREE_POINTER/FREE_THROW]
            DIFFICULTY: [0-100]
            FEEDBACK: [Your coaching feedback here]

            Keep the tone direct, constructive, and motivating like Michael Jordan would coach.
        """.trimIndent()
    }

    private fun buildFormAnalysisPrompt(
        result: ShotResult,
        shotType: ShotType,
        poseLandmarks: List<List<Float>>
    ): String {
        return """
            Analyze this basketball shot's form based on the video frames and pose data provided.

            Shot details:
            - Result: ${result.name}
            - Type: ${shotType.name}

            Evaluate the following biomechanics (score each 0-100):
            1. Elbow Alignment - Is the shooting elbow under the ball and vertically aligned?
            2. Release Height - Is the elbow at or above eye level at release?
            3. Knee-to-Toe Alignment - Are knees over toes for proper balance?
            4. Follow Through - Complete arm extension and wrist snap?
            5. Shoulder Alignment - Shoulders square to the basket?
            6. Jump Consistency - Similar motion to proper shooting form?

            Format your response EXACTLY as:
            ELBOW_ALIGNMENT: [0-100]
            RELEASE_HEIGHT: [0-100]
            KNEE_TO_TOE: [0-100]
            FOLLOW_THROUGH: [0-100]
            SHOULDER_ALIGNMENT: [0-100]
            JUMP_CONSISTENCY: [0-100]
            ARC_HEIGHT: [height in meters]
            ENTRY_ANGLE: [angle in degrees]
        """.trimIndent()
    }

    private fun buildCoachingPrompt(
        shot: Shot,
        recentShots: List<Shot>,
        stats: SessionStats
    ): String {
        val recentShotsDesc = recentShots.takeLast(5).joinToString {
            "${it.result.name} ${it.shotType.name}"
        }

        return """
            You are Michael Jordan coaching a casual basketball player. Generate brief, direct coaching feedback for their latest shot.

            Latest shot:
            - Result: ${shot.result.name}
            - Type: ${shot.shotType.name}
            - Form score: ${shot.formMetrics?.overallScore ?: "N/A"}

            Recent shots: $recentShotsDesc

            Session stats:
            - ${stats.shotsMade}/${stats.totalShots} (${stats.percentage}%)
            - Streak: ${stats.currentStreak}

            Provide 1-2 sentences of direct, constructive feedback. Keep it real and motivating.
            Focus on one key improvement area if they missed, or reinforcement if they made it.
        """.trimIndent()
    }

    private fun parseShotAnalysis(text: String): ShotAnalysis {
        val lines = text.lines().associate { line ->
            val parts = line.split(":", limit = 2)
            if (parts.size == 2) {
                parts[0].trim() to parts[1].trim()
            } else {
                "" to ""
            }
        }

        val result = when (lines["RESULT"]?.uppercase()) {
            "MADE" -> ShotResult.MADE
            "MISSED" -> ShotResult.MISSED
            else -> ShotResult.MISSED
        }

        val shotType = when (lines["SHOT_TYPE"]?.uppercase()) {
            "LAYUP" -> ShotType.LAYUP
            "THREE_POINTER" -> ShotType.THREE_POINTER
            "FREE_THROW" -> ShotType.FREE_THROW
            else -> ShotType.MID_RANGE
        }

        val difficulty = lines["DIFFICULTY"]?.toIntOrNull()
        val feedback = lines["FEEDBACK"] ?: "Keep shooting!"

        return ShotAnalysis(
            result = result,
            shotType = shotType,
            feedback = feedback,
            formMetrics = null,
            difficulty = difficulty
        )
    }

    private fun parseFormMetrics(text: String): FormMetrics {
        val lines = text.lines().associate { line ->
            val parts = line.split(":", limit = 2)
            if (parts.size == 2) {
                parts[0].trim() to parts[1].trim()
            } else {
                "" to ""
            }
        }

        val elbowAlignment = lines["ELBOW_ALIGNMENT"]?.toIntOrNull()
        val releaseHeight = lines["RELEASE_HEIGHT"]?.toIntOrNull()
        val kneeToToe = lines["KNEE_TO_TOE"]?.toIntOrNull()
        val followThrough = lines["FOLLOW_THROUGH"]?.toIntOrNull()
        val shoulderAlignment = lines["SHOULDER_ALIGNMENT"]?.toIntOrNull()
        val jumpConsistency = lines["JUMP_CONSISTENCY"]?.toIntOrNull()
        val arcHeight = lines["ARC_HEIGHT"]?.toFloatOrNull()
        val entryAngle = lines["ENTRY_ANGLE"]?.toFloatOrNull()

        val metrics = FormMetrics(
            elbowAlignment = elbowAlignment,
            releaseHeight = releaseHeight,
            kneeToToeAlignment = kneeToToe,
            followThrough = followThrough,
            shoulderAlignment = shoulderAlignment,
            jumpConsistency = jumpConsistency,
            arcHeight = arcHeight,
            entryAngle = entryAngle
        )

        return metrics.copy(
            overallScore = FormMetrics.calculateOverall(metrics)
        )
    }
}

data class SessionStats(
    val shotsMade: Int,
    val shotsMissed: Int,
    val totalShots: Int,
    val percentage: Float,
    val currentStreak: Int
)
