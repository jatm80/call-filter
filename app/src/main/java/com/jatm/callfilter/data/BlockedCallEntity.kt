package com.jatm.callfilter.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_calls")
data class BlockedCallEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, @ColumnInfo(name = "phone_number") val phoneNumber: String, @ColumnInfo(name = "rule_id") val ruleId: Long?, val timestamp: Long = System.currentTimeMillis())
