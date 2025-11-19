package com.example.bballwithai.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long? = null,
    val totalShots: Int = 0,
    val shotsMade: Int = 0,
    val shotsMissed: Int = 0,
    val twoPointersMade: Int = 0,
    val twoPointersMissed: Int = 0,
    val threePointersMade: Int = 0,
    val threePointersMissed: Int = 0,
    val layupsMade: Int = 0,
    val layupsMissed: Int = 0,
    val longestStreak: Int = 0,
    val videoPath: String? = null,
    val notes: String? = null
) {
    val duration: Long
        get() = (endTime ?: System.currentTimeMillis()) - startTime

    val shootingPercentage: Float
        get() = if (totalShots > 0) (shotsMade.toFloat() / totalShots.toFloat()) * 100f else 0f

    val twoPointerPercentage: Float
        get() {
            val total = twoPointersMade + twoPointersMissed
            return if (total > 0) (twoPointersMade.toFloat() / total.toFloat()) * 100f else 0f
        }

    val threePointerPercentage: Float
        get() {
            val total = threePointersMade + threePointersMissed
            return if (total > 0) (threePointersMade.toFloat() / total.toFloat()) * 100f else 0f
        }

    val layupPercentage: Float
        get() {
            val total = layupsMade + layupsMissed
            return if (total > 0) (layupsMade.toFloat() / total.toFloat()) * 100f else 0f
        }
}
