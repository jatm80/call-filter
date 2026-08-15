package com.jatm.callfilter.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao interface BlockedCallDao {
    @Query("SELECT * FROM blocked_calls ORDER BY timestamp DESC LIMIT 500") fun observeRecent(): Flow<List<BlockedCallEntity>>
    @Insert suspend fun insert(call: BlockedCallEntity)
    @Query("DELETE FROM blocked_calls") suspend fun clear()
    @Query("DELETE FROM blocked_calls WHERE id NOT IN (SELECT id FROM blocked_calls ORDER BY timestamp DESC LIMIT :keep)") suspend fun trimTo(keep: Int = 500)
}
