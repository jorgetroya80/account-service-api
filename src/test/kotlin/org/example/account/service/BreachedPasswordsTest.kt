package org.example.account.service

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BreachedPasswordsTest {

    private val breached = BreachedPasswords()

    @Test
    fun `loads the 12 test entries from classpath file`() {
        listOf(
            "PasswordForJanuary", "PasswordForFebruary", "PasswordForMarch", "PasswordForApril",
            "PasswordForMay", "PasswordForJune", "PasswordForJuly", "PasswordForAugust",
            "PasswordForSeptember", "PasswordForOctober", "PasswordForNovember", "PasswordForDecember",
        ).forEach { assertTrue(breached.isBreached(it), "missing $it") }
    }

    @Test
    fun `lookup is case insensitive`() {
        assertTrue(breached.isBreached("passwordforjune"))
        assertTrue(breached.isBreached("PASSWORDFORJUNE"))
    }

    @Test
    fun `unknown password is not breached`() {
        assertFalse(breached.isBreached("B3Fagws6zcBa"))
    }

    @Test
    fun `blank lines in file never match`() {
        assertFalse(breached.isBreached(""))
        assertFalse(breached.isBreached("   "))
    }
}
