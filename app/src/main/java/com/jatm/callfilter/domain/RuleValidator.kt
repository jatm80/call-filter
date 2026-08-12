package com.jatm.callfilter.domain

data class ValidationResult(val canonicalValue: String, val warning: String? = null)

class RuleValidator(private val normaliser: NumberNormaliser = NumberNormaliser()) {
    fun validate(type: RuleType, input: String, existingRules: List<Rule>): Result<ValidationResult> {
        val canonical = when (type) {
            RuleType.EXACT -> normaliser.normaliseCompleteNumber(input)
            RuleType.PREFIX -> normaliser.normalisePrefix(input)
        } ?: return Result.failure(IllegalArgumentException("Invalid ${type.name.lowercase()} rule"))
        if (existingRules.any { it.type == type && it.value == canonical }) return Result.failure(IllegalArgumentException("Duplicate rule"))
        val warning = if (type == RuleType.PREFIX && canonical in setOf("+61", "+612", "+613", "+614", "+617", "+618")) "This is a broad rule and may block many Australian calls." else null
        return Result.success(ValidationResult(canonical, warning))
    }
}
