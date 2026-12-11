package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.net.http.HttpResponse
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

/** Authentication rules for `GET /api/empl/payment`. Payroll content is covered in PayrollRetrievalEndToEndTest. */
class PaymentEndToEndTest : ApiEndToEndTest() {

    private fun assertUnauthorizedBody(response: HttpResponse<String>) {
        assertEquals(401, response.statusCode())
        val body = parse(response.body())
        assertNotNull(body["timestamp"])
        assertEquals(401, body["status"])
        assertEquals("Unauthorized", body["error"])
        assertEquals("", body["message"])
        assertEquals(PAYMENT_PATH, body["path"])
    }

    @ParameterizedTest(name = "login {0} with correct password is authenticated")
    @ValueSource(strings = ["johndoe@acme.com", "JohnDoe@acme.com", "JOHNDOE@ACME.COM"])
    fun `correct credentials are authenticated in any email case`(login: String) {
        signupJohnAsUser("JohnDoe@acme.com")

        val response = get(PAYMENT_PATH, basic(login, JOHN_PASSWORD))

        assertEquals(200, response.statusCode())
    }

    @Test
    fun `wrong password returns 401`() {
        signupJohnAsUser()

        val response = get(PAYMENT_PATH, basic("johndoe@acme.com", "no_secret"))

        assertUnauthorizedBody(response)
    }

    @Test
    fun `missing authorization header returns 401`() {
        signupJohnAsUser()

        assertUnauthorizedBody(get(PAYMENT_PATH))
    }

    @Test
    fun `unknown user returns 401`() {
        signupJohnAsUser()

        assertUnauthorizedBody(get(PAYMENT_PATH, basic("nobody@acme.com", JOHN_PASSWORD)))
    }

    @Test
    fun `response never contains password`() {
        signupJohnAsUser()

        val response = get(PAYMENT_PATH, basic("johndoe@acme.com", JOHN_PASSWORD))

        assertEquals(200, response.statusCode())
        assertFalse(response.body().contains("password"))
        assertFalse(response.body().contains(JOHN_PASSWORD))
    }
}
