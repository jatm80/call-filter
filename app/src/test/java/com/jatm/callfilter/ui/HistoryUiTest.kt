package com.jatm.callfilter.ui

import com.jatm.callfilter.data.BlockedCallEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.text.DateFormat
import java.text.FieldPosition
import java.text.ParsePosition
import java.util.Date

class HistoryUiTest {
    @Test fun `history item keys use ids when present`() {
        val call = BlockedCallEntity(id = 42, phoneNumber = "Private/unknown", ruleId = null, timestamp = 1)

        assertEquals("blocked-call-42", historyItemKey(call, index = 0))
    }

    @Test fun `history item keys are unique for duplicate default ids`() {
        val first = BlockedCallEntity(id = 0, phoneNumber = "Private/unknown", ruleId = null, timestamp = 10)
        val second = BlockedCallEntity(id = 0, phoneNumber = "Private/unknown", ruleId = null, timestamp = 10)

        assertNotEquals(historyItemKey(first, index = 0), historyItemKey(second, index = 1))
    }

    @Test fun `non-positive timestamps render as unknown time`() {
        assertEquals("Unknown time", formatBlockedCallTimestamp(0))
        assertEquals("Unknown time", formatBlockedCallTimestamp(Long.MIN_VALUE))
    }

    @Test fun `date format exceptions render as unknown time`() {
        val throwingFormat = object : DateFormat() {
            override fun format(date: Date, toAppendTo: StringBuffer, fieldPosition: FieldPosition): StringBuffer =
                throw IllegalArgumentException("bad timestamp")

            override fun parse(source: String, pos: ParsePosition): Date? = null
        }

        assertEquals("Unknown time", formatBlockedCallTimestamp(1, throwingFormat))
    }
}
