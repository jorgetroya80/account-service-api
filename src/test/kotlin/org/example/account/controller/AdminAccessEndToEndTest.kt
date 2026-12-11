package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AdminAccessEndToEndTest : ApiEndToEndTest() {

    private val path = "/api/admin/user/access"
    private val adminAuth = basic("johndoe@acme.com", JOHN_PASSWORD)
    private val ivanAuth = basic("ivanivanov@acme.com", JOHN_PASSWORD)
    private val maryAuth = basic("maryroe@acme.com", JOHN_PASSWORD)

    /** Admin johndoe, user ivanivanov, accountant maryroe. */
    @BeforeEach
    fun seed() {
        jdbc.update("DELETE FROM security_events")
        signupJohn()
        postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))
        accountantAuth()
        jdbc.update("DELETE FROM security_events")
    }

    private fun access(user: String, operation: String, auth: String = adminAuth) =
        put(path, """{"user": "$user", "operation": "$operation"}""", auth)

    private fun events(action: String): List<Map<String, Any?>> =
        jdbc.queryForList("SELECT action, subject, target, path FROM security_events WHERE action = ? ORDER BY id", action)

    private fun failedOf(email: String): Int =
        jdbc.queryForObject("SELECT failed_attempts FROM users WHERE email = ?", Int::class.java, email)!!

    private fun assertError(response: java.net.http.HttpResponse<String>, status: Int, message: String) {
        assertEquals(status, response.statusCode())
        val body = parse(response.body())
        assertEquals(message, body["message"])
        assertEquals(path, body["path"])
    }

    @Test
    fun `lock returns 200 status and the user cannot authenticate afterwards`() {
        val response = access("ivanivanov@acme.com", "LOCK")

        assertEquals(200, response.statusCode())
        assertEquals("User ivanivanov@acme.com locked!", parse(response.body())["status"])
        assertEquals(401, get("/api/empl/payment", ivanAuth).statusCode())
    }

    @Test
    fun `unlock returns 200 status and the user authenticates again`() {
        access("ivanivanov@acme.com", "LOCK")

        val response = access("ivanivanov@acme.com", "UNLOCK")

        assertEquals(200, response.statusCode())
        assertEquals("User ivanivanov@acme.com unlocked!", parse(response.body())["status"])
        assertEquals(200, get("/api/empl/payment", ivanAuth).statusCode())
    }

    @Test
    fun `lock records LOCK_USER with admin subject and request path`() {
        access("ivanivanov@acme.com", "LOCK")

        val event = events("LOCK_USER").single()
        assertEquals("johndoe@acme.com", event["SUBJECT"])
        assertEquals("Lock user ivanivanov@acme.com", event["TARGET"])
        assertEquals(path, event["PATH"])
    }

    @Test
    fun `unlock records UNLOCK_USER with admin subject`() {
        access("ivanivanov@acme.com", "LOCK")

        access("ivanivanov@acme.com", "UNLOCK")

        val event = events("UNLOCK_USER").single()
        assertEquals("johndoe@acme.com", event["SUBJECT"])
        assertEquals("Unlock user ivanivanov@acme.com", event["TARGET"])
    }

    @Test
    fun `unlock resets the failure counter`() {
        repeat(3) { assertEquals(401, get("/api/empl/payment", basic("ivanivanov@acme.com", "no_secret")).statusCode()) }
        access("ivanivanov@acme.com", "LOCK")

        access("ivanivanov@acme.com", "UNLOCK")

        assertEquals(0, failedOf("ivanivanov@acme.com"))
    }

    @Test
    fun `lock of the administrator returns 400 and records no event`() {
        assertError(access("johndoe@acme.com", "LOCK"), 400, "Can't lock the ADMINISTRATOR!")

        assertEquals(0, events("LOCK_USER").size)
    }

    @Test
    fun `unlock of the administrator returns 200 and records UNLOCK_USER`() {
        val response = access("johndoe@acme.com", "UNLOCK")

        assertEquals(200, response.statusCode())
        assertEquals("User johndoe@acme.com unlocked!", parse(response.body())["status"])
        assertEquals(1, events("UNLOCK_USER").size)
    }

    @Test
    fun `lock of an already locked user returns 200 and records no new event`() {
        access("ivanivanov@acme.com", "LOCK")

        assertEquals(200, access("ivanivanov@acme.com", "LOCK").statusCode())

        assertEquals(1, events("LOCK_USER").size)
    }

    @Test
    fun `unknown user returns 404 User not found`() {
        assertError(access("nobody@acme.com", "LOCK"), 404, "User not found!")
    }

    @Test
    fun `empty user returns 400 must not be empty`() {
        assertError(access("", "LOCK"), 400, "The user must not be empty!")
    }

    @Test
    fun `operation other than LOCK or UNLOCK returns 400 malformed body`() {
        assertError(access("ivanivanov@acme.com", "DELETE"), 400, "Malformed request body!")
    }

    @Test
    fun `user calling lock gets 403 and ACCESS_DENIED is recorded`() {
        assertEquals(403, access("maryroe@acme.com", "LOCK", ivanAuth).statusCode())

        assertEquals("/api/admin/user/access", jdbc.queryForObject(
            "SELECT path FROM security_events WHERE action = 'ACCESS_DENIED'", String::class.java))
    }

    @Test
    fun `accountant calling lock gets 403`() {
        assertEquals(403, access("ivanivanov@acme.com", "LOCK", maryAuth).statusCode())
    }
}
