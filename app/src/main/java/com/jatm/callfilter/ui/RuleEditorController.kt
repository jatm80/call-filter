package com.jatm.callfilter.ui

import com.jatm.callfilter.domain.Rule
import com.jatm.callfilter.domain.RuleType
import com.jatm.callfilter.domain.RuleValidator

data class RuleEditorState(
    val pendingRule: Rule? = null,
    val error: String? = null,
    val warning: String? = null,
)

class RuleEditorController(private val validator: RuleValidator = RuleValidator()) {
    fun validateForAdd(
        type: RuleType,
        input: String,
        existingRules: List<Rule>,
        addAnyway: Boolean,
    ): RuleEditorState {
        val result = validator.validate(type, input, existingRules)
        val validation = result.getOrElse { return RuleEditorState(error = it.message ?: "Invalid rule") }

        if (validation.warning != null && !addAnyway) {
            return RuleEditorState(warning = validation.warning)
        }

        return RuleEditorState(
            pendingRule = Rule(type = type, value = validation.canonicalValue),
            warning = validation.warning,
        )
    }
}
