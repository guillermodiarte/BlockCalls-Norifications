package com.guillehack.callblocker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.guillehack.callblocker.data.model.BlockedNumberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedNumberDao {

    @Query("SELECT * FROM blocked_numbers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlockedNumberEntity>>

    @Query("SELECT * FROM blocked_numbers ORDER BY createdAt DESC")
    suspend fun getAll(): List<BlockedNumberEntity>

    @Query("SELECT * FROM blocked_numbers WHERE normalizedDigits = :normalizedDigits LIMIT 1")
    suspend fun findByNormalizedDigits(normalizedDigits: String): BlockedNumberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BlockedNumberEntity): Long

    @Update
    suspend fun update(entity: BlockedNumberEntity)

    @Delete
    suspend fun delete(entity: BlockedNumberEntity)

    @Query("DELETE FROM blocked_numbers WHERE id = :id")
    suspend fun deleteById(id: Long)
}
