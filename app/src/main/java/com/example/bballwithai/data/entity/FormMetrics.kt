package com.example.bballwithai.data.entity

/**
 * Biomechanics data for shot form analysis
 * Scores are 0-100, where 100 is perfect form
 */
data class FormMetrics(
    // Elbow position - vertical alignment of shooting arm
    val elbowAlignment: Int? = null,

    // Release height - elbow position relative to eyes
    val releaseHeight: Int? = null,

    // Knee-to-toe alignment - lower body balance
    val kneeToToeAlignment: Int? = null,

    // Follow through - wrist snap and arm extension
    val followThrough: Int? = null,

    // Arc height of the ball (in meters or normalized units)
    val arcHeight: Float? = null,

    // Entry angle into the basket (degrees)
    val entryAngle: Float? = null,

    // Shoulder alignment - square to basket
    val shoulderAlignment: Int? = null,

    // Jump consistency - similar to previous shots
    val jumpConsistency: Int? = null,

    // Overall form score (average of all metrics)
    val overallScore: Int? = null
) {
    companion object {
        fun calculateOverall(metrics: FormMetrics): Int {
            val scores = listOf(
                metrics.elbowAlignment,
                metrics.releaseHeight,
                metrics.kneeToToeAlignment,
                metrics.followThrough,
                metrics.shoulderAlignment,
                metrics.jumpConsistency
            ).filterNotNull()

            return if (scores.isNotEmpty()) {
                scores.average().toInt()
            } else {
                0
            }
        }
    }
}
