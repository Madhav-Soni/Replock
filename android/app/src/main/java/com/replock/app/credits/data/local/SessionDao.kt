package com.replock.app.credits.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.replock.app.credits.domain.SessionStatus

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSession(session: SessionEntity): Long

    @Query("SELECT * FROM sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getSession(sessionId: String): SessionEntity?

    @Query("UPDATE sessions SET status = :status, endTimeMs = :endTimeMs WHERE sessionId = :sessionId")
    suspend fun updateSessionStatus(sessionId: String, status: SessionStatus, endTimeMs: Long)

    @Query("UPDATE sessions SET validReps = validReps + 1 WHERE sessionId = :sessionId")
    suspend fun incrementValidReps(sessionId: String)

    @Query("UPDATE sessions SET rejectedReps = rejectedReps + 1 WHERE sessionId = :sessionId")
    suspend fun incrementRejectedReps(sessionId: String)

    @Query("SELECT * FROM sessions ORDER BY startTimeMs DESC")
    suspend fun getAllSessions(): List<SessionEntity>

    @Query("UPDATE sessions SET status = :interruptedStatus, endTimeMs = :endTimeMs WHERE endTimeMs IS NULL AND sessionId != :excludeSessionId")
    suspend fun closeStaleSessions(
        endTimeMs: Long,
        excludeSessionId: String = "",
        interruptedStatus: SessionStatus = SessionStatus.INTERRUPTED
    ): Int
}
