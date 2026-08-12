package com.jatm.callfilter.data

import com.jatm.callfilter.domain.Rule
import kotlinx.coroutines.flow.map

class RuleRepository(private val ruleDao: RuleDao) {
    fun observeRules() = ruleDao.observeRules().map { list -> list.map { it.toDomain() } }
    suspend fun enabledRules(): List<Rule> = ruleDao.enabledRules().map { it.toDomain() }
    suspend fun add(rule: Rule): Long = ruleDao.insert(rule.toEntity())
    suspend fun update(rule: Rule) = ruleDao.update(rule.toEntity())
    suspend fun toggleEnabled(rule: Rule) = update(rule.copy(enabled = !rule.enabled))
    suspend fun delete(rule: Rule) = ruleDao.delete(rule.toEntity())
}
