package com.jatm.callfilter.domain

data class Rule(val id: Long = 0, val type: RuleType, val value: String, val enabled: Boolean = true, val createdAt: Long = System.currentTimeMillis())
