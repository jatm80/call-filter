package com.jatm.callfilter.domain

import org.junit.Assert.*
import org.junit.Test

class RuleMatcherTest {
    private val matcher = RuleMatcher()
    @Test fun exactMatchBlocks() { assertTrue(matcher.shouldBlock("+61412345678", listOf(Rule(type = RuleType.EXACT, value = "+61412345678")))) }
    @Test fun prefixMatchBlocks() { assertTrue(matcher.shouldBlock("+61281234567", listOf(Rule(type = RuleType.PREFIX, value = "+6128")))) }
    @Test fun nonMatchAllows() { assertFalse(matcher.shouldBlock("+61291234567", listOf(Rule(type = RuleType.PREFIX, value = "+6128")))) }
}
