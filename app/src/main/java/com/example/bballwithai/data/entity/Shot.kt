package com.example.bballwithai.data.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ShotType {
    LAYUP,
    MID_RANGE,
    THREE_POINTER,
    FREE_THROW,
    DUNK
}

enum class ShotResult {
    MADE,
    MISSED
}

@Entity(
    tableName = "shots",
    foreignKeys = [
        ForeignKey(
            entity = Session::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class Shot(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val timestamp: Long,
    val result: ShotResult,
    val shotType: ShotType,
    val positionX: Float? = null, // Court position X (0-1 normalized)
    val positionY: Float? = null, // Court position Y (0-1 normalized)
    val videoTimestamp: Long? = null, // Timestamp in video file
    val videoClipPath: String? = null, // Path to individual shot clip
    val feedback: String? = null, // AI-generated feedback
    val difficulty: Int? = null, // Shot difficulty score (0-100)
    @Embedded(prefix = "form_")
    val formMetrics: FormMetrics? = null,
    val consecutiveMakes: Int = 0, // Streak at time of shot
    val analyzed: Boolean = false // Whether Gemini has analyzed this shot
)
