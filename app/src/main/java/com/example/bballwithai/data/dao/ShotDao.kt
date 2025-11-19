package com.example.bballwithai.data.dao

import androidx.room.*
import com.example.bballwithai.data.entity.Shot
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType
import kotlinx.coroutines.flow.Flow

@Dao
interface ShotDao {
    @Query("SELECT * FROM shots WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getShotsBySession(sessionId: Long): Flow<List<Shot>>

    @Query("SELECT * FROM shots WHERE id = :shotId")
    fun getShotById(shotId: Long): Flow<Shot?>

    @Query("SELECT * FROM shots WHERE sessionId = :sessionId AND analyzed = 0 ORDER BY timestamp ASC")
    fun getUnanalyzedShots(sessionId: Long): Flow<List<Shot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShot(shot: Shot): Long

    @Update
    suspend fun updateShot(shot: Shot)

    @Delete
    suspend fun deleteShot(shot: Shot)

    @Query("SELECT COUNT(*) FROM shots WHERE sessionId = :sessionId")
    fun getShotCountBySession(sessionId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM shots WHERE sessionId = :sessionId AND result = :result")
    fun getShotCountByResult(sessionId: Long, result: ShotResult): Flow<Int>

    @Query("SELECT * FROM shots WHERE sessionId = :sessionId AND shotType = :shotType ORDER BY timestamp ASC")
    fun getShotsByType(sessionId: Long, shotType: ShotType): Flow<List<Shot>>

    @Query("""
        SELECT * FROM shots
        WHERE sessionId = :sessionId
        AND positionX IS NOT NULL
        AND positionY IS NOT NULL
        ORDER BY timestamp ASC
    """)
    fun getShotsWithPosition(sessionId: Long): Flow<List<Shot>>

    @Query("SELECT MAX(consecutiveMakes) FROM shots WHERE sessionId = :sessionId")
    fun getMaxStreak(sessionId: Long): Flow<Int?>
}
