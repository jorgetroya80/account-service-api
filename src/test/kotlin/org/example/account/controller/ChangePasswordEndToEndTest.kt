package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.net.http.HttpResponse
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ChangePasswordEndToEndTest : ApiEndToEndTest() {

    private val changePath = "/api/auth/changepass"
    private val newPassword = "bZPGqH7fTJWW"

    private fun changeBody(password: String?): String =
        if (password == null) "{}" else """{"new_password": "$password"}"""

    private fun assertBadRequest(response: HttpResponse<String>, message: String?) {
        assertEquals(400, response.statusCode())
        val body = parse(response.body())
        assertNotNull(body["timestamp"])
        assertEquals(400, body["status"])
        assertEquals("Bad Request", body["error"])
        assertEquals(changePath, body["path"])
        if (message != null) assertEquals(message, body["message"])
    }

    private fun authJohn() = basic("johndoe@acme.com", JOHN_PASSWORD)

    @Test
    fun `example 3 - change returns 200 with email and status`() {
        signupJohnAsUser()

        val response = postChangePass(changeBody(newPassword), authJohn())

        assertEquals(200, response.statusCode())
        assertEquals(
            mapOf(
                "email" to "johndoe@acme.com",
                "status" to "The password has been updated successfully",
            ),
            parse(response.body()),
        )
    }

    @Test
    fun `old password stops working and new password works after change`() {
        signupJohnAsUser()
        postChangePass(changeBody(newPassword), authJohn())

        assertEquals(401, get(PAYMENT_PATH, authJohn()).statusCode())
        assertEquals(200, get(PAYMENT_PATH, basic("johndoe@acme.com", newPassword)).statusCode())
    }

    @Test
    fun `new password is stored as BCrypt hash matching the new password`() {
        signupJohnAsUser()

        postChangePass(changeBody(newPassword), authJohn())

        val stored = jdbc.queryForObject(
            "SELECT password FROM users WHERE email = ?", String::class.java, "johndoe@acme.com",
        )!!
        assertFalse(stored == newPassword)
        assertTrue(BCryptPasswordEncoder().matches(newPassword, stored))
    }

    @Test
    fun `example 4 - same password returns 400 must be different`() {
        signupJohnAsUser()
        postChangePass(changeBody(newPassword), authJohn())

        val response = postChangePass(changeBody(newPassword), basic("johndoe@acme.com", newPassword))

        assertBadRequest(response, "The passwords must be different!")
    }

    @Test
    fun `new password shorter than 12 chars returns 400 length message`() {
        signupJohnAsUser()

        val response = postChangePass(changeBody("secret"), authJohn())

        assertBadRequest(response, "Password length must be 12 chars minimum!")
    }

    @Test
    fun `breached new password returns 400 breached message`() {
        signupJohnAsUser()

        val response = postChangePass(changeBody("PasswordForJune"), authJohn())

        assertBadRequest(response, "The password is in the hacker's database!")
    }

    @Test
    fun `blank new_password returns 400`() {
        signupJohnAsUser()

        assertBadRequest(postChangePass(changeBody(""), authJohn()), null)
    }

    @Test
    fun `missing new_password returns 400`() {
        signupJohnAsUser()

        assertBadRequest(postChangePass(changeBody(null), authJohn()), null)
    }

    @Test
    fun `wrong current password returns 401 and changes nothing`() {
        signupJohnAsUser()

        val response = postChangePass(changeBody(newPassword), basic("johndoe@acme.com", "no_secret"))

        assertEquals(401, response.statusCode())
        assertEquals(200, get(PAYMENT_PATH, authJohn()).statusCode())
    }

    @Test
    fun `anonymous request returns 401`() {
        signupJohnAsUser()

        assertEquals(401, postChangePass(changeBody(newPassword), null).statusCode())
    }

    @Test
    fun `change response never contains password`() {
        signupJohnAsUser()

        val response = postChangePass(changeBody(newPassword), authJohn())

        assertEquals(200, response.statusCode())
        assertEquals(setOf("email", "status"), parse(response.body()).keys)
        assertFalse(response.body().contains(newPassword))
    }
}
