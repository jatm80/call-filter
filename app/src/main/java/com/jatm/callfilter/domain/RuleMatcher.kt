package com.jatm.callfilter.domain

class RuleMatcher {
    fun findMatch(number: String, rules: List<Rule>): Rule? = rules.firstOrNull { rule ->
        rule.enabled && when (rule.type) {
            RuleType.EXACT -> number == rule.value
            RuleType.PREFIX -> number.startsWith(rule.value)
        }
    }
    fun shouldBlock(number: String, rules: List<Rule>): Boolean = findMatch(number, rules) != null
}
