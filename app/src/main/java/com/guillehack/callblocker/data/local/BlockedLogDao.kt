package com.guillehack.callblocker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.guillehack.callblocker.data.model.BlockedLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedLogDao {

    @Query("SELECT * FROM blocked_logs ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<BlockedLogEntity>>

    @Query("SELECT COUNT(*) FROM blocked_logs")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: BlockedLogEntity): Long

    @Query("DELETE FROM blocked_logs")
    suspend fun clearAll()
}
