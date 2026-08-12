package com.jatm.callfilter.domain

import org.junit.Assert.*
import org.junit.Test

class RuleValidatorTest {
    private val validator = RuleValidator()
    @Test fun duplicateRejected() {
        val result = validator.validate(RuleType.PREFIX, "02 8*", listOf(Rule(type = RuleType.PREFIX, value = "+6128")))
        assertTrue(result.isFailure)
    }
    @Test fun broadRuleWarns() {
        val result = validator.validate(RuleType.PREFIX, "04*", emptyList()).getOrThrow()
        assertNotNull(result.warning)
    }
}
