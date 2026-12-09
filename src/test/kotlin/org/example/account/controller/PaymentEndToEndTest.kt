package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class PaymentEndToEndTest : ApiEndToEndTest() {

    private fun assertUnauthorizedBody(response: java.net.http.HttpResponse<String>) {
        assertEquals(401, response.statusCode())
        val body = parse(response.body())
        assertNotNull(body["timestamp"])
        assertEquals(401, body["status"])
        assertEquals("Unauthorized", body["error"])
        assertEquals("", body["message"])
        assertEquals(PAYMENT_PATH, body["path"])
    }

    @ParameterizedTest(name = "example 4/5 - login {0} with correct password returns user")
    @ValueSource(strings = ["johndoe@acme.com", "JohnDoe@acme.com", "JOHNDOE@ACME.COM"])
    fun `correct credentials return the user in lowercase email`(login: String) {
        signupJohn("JohnDoe@acme.com")

        val response = get(PAYMENT_PATH, basic(login, JOHN_PASSWORD))

        assertEquals(200, response.statusCode())
        val body = parse(response.body())
        assertEquals(setOf("id", "name", "lastname", "email"), body.keys)
        assertNotNull(body["id"])
        assertEquals("John", body["name"])
        assertEquals("Doe", body["lastname"])
        assertEquals("johndoe@acme.com", body["email"])
    }

    @Test
    fun `returned id matches the id assigned at signup`() {
        val signupId = parse(signupJohn().body())["id"]
        assertNotNull(signupId)

        val response = get(PAYMENT_PATH, basic("johndoe@acme.com", JOHN_PASSWORD))

        assertEquals(200, response.statusCode())
        assertEquals(signupId, parse(response.body())["id"])
    }

    @Test
    fun `wrong password returns 401`() {
        signupJohn()

        val response = get(PAYMENT_PATH, basic("johndoe@acme.com", "no_secret"))

        assertUnauthorizedBody(response)
    }

    @Test
    fun `missing authorization header returns 401`() {
        signupJohn()

        assertUnauthorizedBody(get(PAYMENT_PATH))
    }

    @Test
    fun `unknown user returns 401`() {
        signupJohn()

        assertUnauthorizedBody(get(PAYMENT_PATH, basic("nobody@acme.com", JOHN_PASSWORD)))
    }

    @Test
    fun `payment response never contains password`() {
        signupJohn()

        val response = get(PAYMENT_PATH, basic("johndoe@acme.com", JOHN_PASSWORD))

        assertEquals(200, response.statusCode())
        assertFalse(response.body().contains("password"))
        assertFalse(response.body().contains(JOHN_PASSWORD))
    }
}
