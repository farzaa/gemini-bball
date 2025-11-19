package com.example.bballwithai.data.repository

import com.example.bballwithai.data.dao.SessionDao
import com.example.bballwithai.data.dao.ShotDao
import com.example.bballwithai.data.entity.Session
import com.example.bballwithai.data.entity.Shot
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType
import com.example.bballwithai.utils.AppLogger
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

    suspend fun insertSession(session: Session): Long {
        AppLogger.logDatabase("Inserting new session - Start time: ${session.startTime}")
        val startTime = System.currentTimeMillis()
        val id = sessionDao.insertSession(session)
        val duration = System.currentTimeMillis() - startTime
        AppLogger.logDatabase("Session inserted with ID: $id in ${duration}ms")
        return id
    }

    suspend fun updateSession(session: Session) {
        AppLogger.logDatabase(
            "Updating session ${session.id} - Total shots: ${session.totalShots}, " +
            "Made: ${session.shotsMade}, Missed: ${session.shotsMissed}"
        )
        val startTime = System.currentTimeMillis()
        sessionDao.updateSession(session)
        val duration = System.currentTimeMillis() - startTime
        AppLogger.logDatabase("Session ${session.id} updated in ${duration}ms")
    }

    suspend fun deleteSession(session: Session) {
        AppLogger.logDatabase("Deleting session ${session.id}")
        sessionDao.deleteSession(session)
    }

    fun getSessionCount(): Flow<Int> = sessionDao.getSessionCount()

    fun getAverageShootingPercentage(): Flow<Float?> = sessionDao.getAverageShootingPercentage()

    // Shot operations
    fun getShotsBySession(sessionId: Long): Flow<List<Shot>> = shotDao.getShotsBySession(sessionId)

    fun getShotById(shotId: Long): Flow<Shot?> = shotDao.getShotById(shotId)

    fun getUnanalyzedShots(sessionId: Long): Flow<List<Shot>> = shotDao.getUnanalyzedShots(sessionId)

    suspend fun insertShot(shot: Shot): Long {
        AppLogger.logDatabase(
            "Inserting shot - Session: ${shot.sessionId}, Result: ${shot.result}, " +
            "Type: ${shot.shotType}, Analyzed: ${shot.analyzed}"
        )
        val startTime = System.currentTimeMillis()
        val id = shotDao.insertShot(shot)
        val duration = System.currentTimeMillis() - startTime
        AppLogger.logDatabase("Shot inserted with ID: $id in ${duration}ms")
        return id
    }

    suspend fun updateShot(shot: Shot) {
        AppLogger.logDatabase("Updating shot ${shot.id} for session ${shot.sessionId}")
        shotDao.updateShot(shot)
    }

    suspend fun deleteShot(shot: Shot) {
        AppLogger.logDatabase("Deleting shot ${shot.id}")
        shotDao.deleteShot(shot)
    }

    fun getShotCountBySession(sessionId: Long): Flow<Int> = shotDao.getShotCountBySession(sessionId)

    fun getShotCountByResult(sessionId: Long, result: ShotResult): Flow<Int> =
        shotDao.getShotCountByResult(sessionId, result)

    fun getShotsByType(sessionId: Long, shotType: ShotType): Flow<List<Shot>> =
        shotDao.getShotsByType(sessionId, shotType)

    fun getShotsWithPosition(sessionId: Long): Flow<List<Shot>> =
        shotDao.getShotsWithPosition(sessionId)

    fun getMaxStreak(sessionId: Long): Flow<Int?> = shotDao.getMaxStreak(sessionId)
}
