package org.example.account.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PeriodTest {

    @Test
    fun `parses mm-YYYY into year and month`() {
        assertEquals(Period.parse("01-2021"), Period(year = 2021, month = 1))
    }

    @Test
    fun `accepts December`() {
        assertEquals(Period.parse("12-2021"), Period(year = 2021, month = 12))
    }

    @Test
    fun `rejects invalid values`() {
        val invalid = listOf(
            "13-2021",  // month out of range
            "00-2021",  // month zero
            "1-2021",   // month not zero padded
            "01-21",    // short year
            "2021-01",  // wrong order
            "",         // empty
            " 01-2021", // whitespace
            "01/2021",  // wrong separator
            "ab-2021",  // not digits
        )
        invalid.forEach { assertNull(Period.parse(it), "expected invalid: '$it'") }
    }

    @Test
    fun `rejects null`() {
        assertNull(Period.parse(null))
    }

    @Test
    fun `label is full month name and year`() {
        assertEquals("January-2021", Period(2021, 1).label())
        assertEquals("December-2020", Period(2020, 12).label())
    }
}
