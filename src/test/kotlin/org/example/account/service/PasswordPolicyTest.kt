package org.example.account.service

import org.example.account.exception.BadRequestException

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PasswordPolicyTest {

    private val policy = PasswordPolicy(BreachedPasswords())

    private val lengthMessage = "Password length must be 12 chars minimum!"
    private val breachedMessage = "The password is in the hacker's database!"

    @Test
    fun `11 chars is rejected with length message`() {
        val e = assertFailsWith<BadRequestException> { policy.check("abcdefghijk") }
        assertEquals(lengthMessage, e.message)
    }

    @Test
    fun `12 chars is accepted`() {
        policy.check("abcdefghijkl")
    }

    @Test
    fun `short breached-looking password fails on length first`() {
        val e = assertFailsWith<BadRequestException> { policy.check("secret") }
        assertEquals(lengthMessage, e.message)
    }

    @ParameterizedTest(name = "breached {0} is rejected")
    @ValueSource(
        strings = [
            "PasswordForJanuary", "PasswordForFebruary", "PasswordForMarch", "PasswordForApril",
            "PasswordForMay", "PasswordForJune", "PasswordForJuly", "PasswordForAugust",
            "PasswordForSeptember", "PasswordForOctober", "PasswordForNovember", "PasswordForDecember",
        ],
    )
    fun `every breached password is rejected`(password: String) {
        val e = assertFailsWith<BadRequestException> { policy.check(password) }
        assertEquals(breachedMessage, e.message)
    }

    @Test
    fun `breached check ignores case`() {
        val e = assertFailsWith<BadRequestException> { policy.check("PASSWORDFORJUNE") }
        assertEquals(breachedMessage, e.message)
    }

    @Test
    fun `non-breached 12 char password is accepted`() {
        policy.check("bZPGqH7fTJWW")
    }
}
