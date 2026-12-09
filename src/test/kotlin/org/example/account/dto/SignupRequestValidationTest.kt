package org.example.account.dto

import org.example.account.dto.SignupRequest

import jakarta.validation.Validation
import jakarta.validation.Validator
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SignupRequestValidationTest {

    companion object {
        private val factory = Validation.buildDefaultValidatorFactory()
        private val validator: Validator = factory.validator

        @JvmStatic
        @AfterAll
        fun closeFactory() = factory.close()
    }

    private val valid = SignupRequest(
        name = "John",
        lastname = "Doe",
        email = "johndoe@acme.com",
        password = "secret",
    )

    private fun violatedFields(request: SignupRequest): Set<String> =
        validator.validate(request).map { it.propertyPath.toString() }.toSet()

    @Test
    fun `valid request has no violations`() {
        assertTrue(violatedFields(valid).isEmpty())
    }

    @Test
    fun `missing name is rejected`() {
        assertEquals(setOf("name"), violatedFields(valid.copy(name = null)))
    }

    @Test
    fun `missing lastname is rejected`() {
        assertEquals(setOf("lastname"), violatedFields(valid.copy(lastname = null)))
    }

    @Test
    fun `missing email is rejected`() {
        assertEquals(setOf("email"), violatedFields(valid.copy(email = null)))
    }

    @Test
    fun `missing password is rejected`() {
        assertEquals(setOf("password"), violatedFields(valid.copy(password = null)))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   "])
    fun `blank fields are rejected`(blank: String) {
        assertEquals(setOf("name"), violatedFields(valid.copy(name = blank)))
        assertEquals(setOf("lastname"), violatedFields(valid.copy(lastname = blank)))
        assertEquals(setOf("email"), violatedFields(valid.copy(email = blank)))
        assertEquals(setOf("password"), violatedFields(valid.copy(password = blank)))
    }

    @ParameterizedTest
    @ValueSource(strings = ["johndoe@acme.com", "JohnDoe@ACME.COM", "john.doe@Acme.Com"])
    fun `corporate emails are accepted in any case`(email: String) {
        assertTrue(violatedFields(valid.copy(email = email)).isEmpty())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "johndoe@google.com",
            "johndoe@acme.com.evil.com",
            "johndoe@notacme.com",
            "johndoe@acme.co",
            "@acme.com",
            "john doe@acme.com",
            "johndoe",
        ],
    )
    fun `non-corporate emails are rejected`(email: String) {
        assertEquals(setOf("email"), violatedFields(valid.copy(email = email)))
    }
}
