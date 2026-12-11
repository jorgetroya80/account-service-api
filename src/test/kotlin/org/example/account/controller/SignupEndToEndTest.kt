package org.example.account.controller

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.example.account.support.ApiEndToEndTest
import java.net.http.HttpResponse
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SignupEndToEndTest : ApiEndToEndTest() {

    private fun assertBadRequestBody(response: HttpResponse<String>, path: String = "/api/auth/signup") {
        assertEquals(400, response.statusCode())
        val body = parse(response.body())
        assertNotNull(body["timestamp"])
        assertEquals(400, body["status"])
        assertEquals("Bad Request", body["error"])
        assertEquals(path, body["path"])
    }

    private fun assertBadRequestWithMessage(response: HttpResponse<String>, message: String) {
        assertBadRequestBody(response)
        assertEquals(message, parse(response.body())["message"])
    }

    @Test
    fun `example 1 - valid signup returns id and user fields without password`() {
        val response = signupJohn("JohnDoe@acme.com")

        assertEquals(200, response.statusCode())
        val body = parse(response.body())
        assertEquals(setOf("id", "name", "lastname", "email", "roles"), body.keys)
        assertNotNull(body["id"])
        assertEquals("John", body["name"])
        assertEquals("Doe", body["lastname"])
        assertEquals("JohnDoe@acme.com", body["email"])
    }

    @Test
    fun `example 2 - occupied email in other case returns 400 User exist`() {
        signupJohn("johndoe@acme.com")

        val response = signupJohn("JohnDoe@acme.com")

        assertBadRequestWithMessage(response, "User exist!")
    }

    @Test
    fun `email is stored in lowercase`() {
        signupJohn("JohnDoe@acme.com")

        val stored = jdbc.queryForObject("SELECT email FROM users", String::class.java)

        assertEquals("johndoe@acme.com", stored)
    }

    @Test
    fun `password is stored as BCrypt hash with strength 13 or higher`() {
        signupJohn("johndoe@acme.com")

        val stored = jdbc.queryForObject("SELECT password FROM users", String::class.java)!!

        assertFalse(stored == JOHN_PASSWORD)
        assertTrue(Regex("^\\$2[aby]\\$(1[3-9]|[2-9]\\d)\\$.+").matches(stored), "not BCrypt >= 13: $stored")
    }

    @Test
    fun `missing name returns 400`() {
        val response = postSignup(
            """
            {
               "lastname": "Doe",
               "email": "johndoe@acme.com",
               "password": "$JOHN_PASSWORD"
            }
            """,
        )

        assertBadRequestBody(response)
    }

    @Test
    fun `non-corporate email returns 400`() {
        val response = postSignup(signupBody("johndoe@google.com", JOHN_PASSWORD))

        assertBadRequestBody(response)
    }

    @Test
    fun `empty password returns 400`() {
        assertBadRequestBody(postSignup(signupBody("johndoe@acme.com", "")))
    }

    @Test
    fun `malformed json returns 400`() {
        assertBadRequestBody(postSignup("{ not json"))
    }

    // --- password policy (stage 3) ---

    @Test
    fun `example 1 - password shorter than 12 chars returns 400 length message`() {
        val response = postSignup(signupBody("johndoe@acme.com", "secret"))

        assertBadRequestWithMessage(response, "Password length must be 12 chars minimum!")
    }

    @Test
    fun `11 chars is rejected and 12 chars is accepted`() {
        assertBadRequestWithMessage(
            postSignup(signupBody("a@acme.com", "abcdefghijk")),
            "Password length must be 12 chars minimum!",
        )
        assertEquals(200, postSignup(signupBody("b@acme.com", "abcdefghijkl")).statusCode())
    }

    @Test
    fun `example 2 - breached password returns 400 breached message`() {
        val response = postSignup(signupBody("johndoe@acme.com", "PasswordForJune"))

        assertBadRequestWithMessage(response, "The password is in the hacker's database!")
    }

    @ParameterizedTest(name = "breached password {0} is rejected")
    @ValueSource(
        strings = [
            "PasswordForJanuary", "PasswordForFebruary", "PasswordForMarch", "PasswordForApril",
            "PasswordForMay", "PasswordForJune", "PasswordForJuly", "PasswordForAugust",
            "PasswordForSeptember", "PasswordForOctober", "PasswordForNovember", "PasswordForDecember",
        ],
    )
    fun `every breached password is rejected`(password: String) {
        assertBadRequestWithMessage(
            postSignup(signupBody("johndoe@acme.com", password)),
            "The password is in the hacker's database!",
        )
    }

    @Test
    fun `breached check is case insensitive`() {
        assertBadRequestWithMessage(
            postSignup(signupBody("johndoe@acme.com", "passwordforjune")),
            "The password is in the hacker's database!",
        )
    }

    @Test
    fun `password check runs before duplicate email check`() {
        signupJohn("johndoe@acme.com")

        val response = postSignup(signupBody("JohnDoe@acme.com", "secret"))

        assertBadRequestWithMessage(response, "Password length must be 12 chars minimum!")
    }
}
