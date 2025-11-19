package com.example.bballwithai.data.repository

import com.example.bballwithai.data.dao.SessionDao
import com.example.bballwithai.data.dao.ShotDao
import com.example.bballwithai.data.entity.Session
import com.example.bballwithai.data.entity.Shot
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType
import kotlinx.coroutines.flow.Flow

class BasketballRepository(
    private val sessionDao: SessionDao,
    private val shotDao: ShotDao
) {
    // Session operations
    fun getAllSessions(): Flow<List<Session>> = sessionDao.getAllSessions()

    fun getSessionById(sessionId: Long): Flow<Session?> = sessionDao.getSessionById(sessionId)

    fun getLatestSession(): Flow<Session?> = sessionDao.getLatestSession()

    fun getActiveSession(): Flow<Session?> = sessionDao.getActiveSession()

    suspend fun insertSession(session: Session): Long = sessionDao.insertSession(session)

    suspend fun updateSession(session: Session) = sessionDao.updateSession(session)

    suspend fun deleteSession(session: Session) = sessionDao.deleteSession(session)

    fun getSessionCount(): Flow<Int> = sessionDao.getSessionCount()

    fun getAverageShootingPercentage(): Flow<Float?> = sessionDao.getAverageShootingPercentage()

    // Shot operations
    fun getShotsBySession(sessionId: Long): Flow<List<Shot>> = shotDao.getShotsBySession(sessionId)

    fun getShotById(shotId: Long): Flow<Shot?> = shotDao.getShotById(shotId)

    fun getUnanalyzedShots(sessionId: Long): Flow<List<Shot>> = shotDao.getUnanalyzedShots(sessionId)

    suspend fun insertShot(shot: Shot): Long = shotDao.insertShot(shot)

    suspend fun updateShot(shot: Shot) = shotDao.updateShot(shot)

    suspend fun deleteShot(shot: Shot) = shotDao.deleteShot(shot)

    fun getShotCountBySession(sessionId: Long): Flow<Int> = shotDao.getShotCountBySession(sessionId)

    fun getShotCountByResult(sessionId: Long, result: ShotResult): Flow<Int> =
        shotDao.getShotCountByResult(sessionId, result)

    fun getShotsByType(sessionId: Long, shotType: ShotType): Flow<List<Shot>> =
        shotDao.getShotsByType(sessionId, shotType)

    fun getShotsWithPosition(sessionId: Long): Flow<List<Shot>> =
        shotDao.getShotsWithPosition(sessionId)

    fun getMaxStreak(sessionId: Long): Flow<Int?> = shotDao.getMaxStreak(sessionId)
}
