package com.jatm.callfilter.domain

import org.junit.Assert.*
import org.junit.Test

class NumberNormaliserTest {
    private val n = NumberNormaliser()
    @Test fun australianMobileNormalises() { assertEquals("+61412345678", n.normaliseCompleteNumber("0412 345 678")) }
    @Test fun nswLandlineNormalises() { assertEquals("+61281234567", n.normaliseCompleteNumber("02 8123 4567")) }
    @Test fun explicitInternationalAccepted() { assertEquals("+14155552671", n.normaliseCompleteNumber("+1 415 555 2671")) }
    @Test fun prefixWildcardRemoved() { assertEquals("+6128", n.normalisePrefix("(02) 8*")) }
    @Test fun mobilePrefixNormalises() { assertEquals("+61412", n.normalisePrefix("0412*")) }
    @Test fun invalidPrefixRejected() { assertNull(n.normalisePrefix("abc")) }
}
