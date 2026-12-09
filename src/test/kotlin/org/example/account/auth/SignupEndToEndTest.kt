package org.example.account.auth

import org.junit.jupiter.api.Test
import org.example.account.ApiEndToEndTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SignupEndToEndTest : ApiEndToEndTest() {

    private fun assertBadRequestBody(response: java.net.http.HttpResponse<String>) {
        assertEquals(400, response.statusCode())
        val body = parse(response.body())
        assertNotNull(body["timestamp"])
        assertEquals(400, body["status"])
        assertEquals("Bad Request", body["error"])
        assertEquals("/api/auth/signup", body["path"])
    }

    @Test
    fun `example 1 - valid signup returns id and user fields without password`() {
        val response = signupJohn("JohnDoe@acme.com")

        assertEquals(200, response.statusCode())
        val body = parse(response.body())
        assertEquals(setOf("id", "name", "lastname", "email"), body.keys)
        assertNotNull(body["id"])
        assertEquals("John", body["name"])
        assertEquals("Doe", body["lastname"])
        assertEquals("JohnDoe@acme.com", body["email"])
    }

    @Test
    fun `example 2 - occupied email in other case returns 400 User exist`() {
        signupJohn("johndoe@acme.com")

        val response = signupJohn("JohnDoe@acme.com")

        assertBadRequestBody(response)
        assertEquals("User exist!", parse(response.body())["message"])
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

        assertFalse(stored == "secret")
        assertTrue(Regex("^\\$2[aby]\\$(1[3-9]|[2-9]\\d)\\$.+").matches(stored), "not BCrypt >= 13: $stored")
    }

    @Test
    fun `example 3 - missing name returns 400`() {
        val response = postSignup(
            """
            {
               "lastname": "Doe",
               "email": "johndoe@acme.com",
               "password": "secret"
            }
            """,
        )

        assertBadRequestBody(response)
    }

    @Test
    fun `non-corporate email returns 400`() {
        val response = postSignup(
            """
            {
               "name": "John",
               "lastname": "Doe",
               "email": "johndoe@google.com",
               "password": "secret"
            }
            """,
        )

        assertBadRequestBody(response)
    }

    @Test
    fun `empty password returns 400`() {
        val response = postSignup(
            """
            {
               "name": "John",
               "lastname": "Doe",
               "email": "johndoe@acme.com",
               "password": ""
            }
            """,
        )

        assertBadRequestBody(response)
    }

    @Test
    fun `malformed json returns 400`() {
        assertBadRequestBody(postSignup("{ not json"))
    }
}
