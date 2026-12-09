package org.example.account.service

import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyFormatterTest {

    @Test
    fun `splits cents into dollars and cents`() {
        assertEquals("1234 dollar(s) 56 cent(s)", MoneyFormatter.format(123456))
    }

    @Test
    fun `zero`() {
        assertEquals("0 dollar(s) 0 cent(s)", MoneyFormatter.format(0))
    }

    @Test
    fun `single digit cents are not zero padded`() {
        assertEquals("0 dollar(s) 5 cent(s)", MoneyFormatter.format(5))
    }

    @Test
    fun `whole dollars`() {
        assertEquals("1 dollar(s) 0 cent(s)", MoneyFormatter.format(100))
    }

    @Test
    fun `largest long without overflow`() {
        assertEquals(
            "92233720368547758 dollar(s) 7 cent(s)",
            MoneyFormatter.format(Long.MAX_VALUE),
        )
    }
}
