package com.jatm.callfilter.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.jatm.callfilter.domain.Rule
import com.jatm.callfilter.domain.RuleType

@Entity(tableName = "rules")
data class RuleEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val type: RuleType, val value: String, val enabled: Boolean = true, val createdAt: Long = System.currentTimeMillis())
fun RuleEntity.toDomain() = Rule(id, type, value, enabled, createdAt)
fun Rule.toEntity() = RuleEntity(id, type, value, enabled, createdAt)
