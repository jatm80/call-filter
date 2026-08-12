package com.jatm.callfilter.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao interface RuleDao {
    @Query("SELECT * FROM rules ORDER BY createdAt DESC") fun observeRules(): Flow<List<RuleEntity>>
    @Query("SELECT * FROM rules WHERE enabled = 1") suspend fun enabledRules(): List<RuleEntity>
    @Insert suspend fun insert(rule: RuleEntity): Long
    @Update suspend fun update(rule: RuleEntity)
    @Delete suspend fun delete(rule: RuleEntity)
}
