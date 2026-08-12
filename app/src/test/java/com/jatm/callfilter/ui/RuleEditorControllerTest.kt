package com.jatm.callfilter.ui

import com.jatm.callfilter.domain.Rule
import com.jatm.callfilter.domain.RuleType
import org.junit.Assert.*
import org.junit.Test

class RuleEditorControllerTest {
    @Test fun validExactRuleCreatesPendingRule() {
        val controller = RuleEditorController()
        val state = controller.validateForAdd(
            type = RuleType.EXACT,
            input = "0412 345 678",
            existingRules = emptyList(),
            addAnyway = false,
        )

        assertEquals("+61412345678", state.pendingRule?.value)
        assertEquals(RuleType.EXACT, state.pendingRule?.type)
        assertNull(state.error)
        assertNull(state.warning)
    }

    @Test fun duplicateRuleReturnsError() {
        val controller = RuleEditorController()
        val state = controller.validateForAdd(
            type = RuleType.PREFIX,
            input = "02 8*",
            existingRules = listOf(Rule(type = RuleType.PREFIX, value = "+6128")),
            addAnyway = false,
        )

        assertNull(state.pendingRule)
        assertEquals("Duplicate rule", state.error)
    }

    @Test fun broadPrefixRequiresAddAnyway() {
        val controller = RuleEditorController()
        val firstState = controller.validateForAdd(
            type = RuleType.PREFIX,
            input = "04*",
            existingRules = emptyList(),
            addAnyway = false,
        )

        assertNull(firstState.pendingRule)
        assertEquals("This is a broad rule and may block many Australian calls.", firstState.warning)

        val addAnywayState = controller.validateForAdd(
            type = RuleType.PREFIX,
            input = "04*",
            existingRules = emptyList(),
            addAnyway = true,
        )

        assertEquals("+614", addAnywayState.pendingRule?.value)
        assertNull(addAnywayState.error)
    }
}
