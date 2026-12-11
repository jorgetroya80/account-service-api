package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BruteForceEndToEndTest : ApiEndToEndTest() {

    private val path = "/api/empl/payment"
    private val ivan = "ivanivanov@acme.com"
    private val wrong = basic(ivan, "no_secret")
    private val right = basic(ivan, JOHN_PASSWORD)

    @BeforeEach
    fun seed() {
        jdbc.update("DELETE FROM security_events")
        signupJohnAsUser()
        assertEquals(200, postSignup(signupBody(ivan, JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov")).statusCode())
    }

    private fun events(): List<Map<String, Any?>> =
        jdbc.queryForList("SELECT action, subject, target, path FROM security_events ORDER BY id")

    private fun actions(): List<String> = events().map { it["ACTION"] as String }

    private fun locked(email: String): Boolean =
        jdbc.queryForObject("SELECT locked FROM users WHERE email = ?", Boolean::class.java, email)!!

    private fun failed(email: String): Int =
        jdbc.queryForObject("SELECT failed_attempts FROM users WHERE email = ?", Int::class.java, email)!!

    private fun failWrong(times: Int, auth: String = wrong) = repeat(times) {
        assertEquals(401, get(path, auth).statusCode())
    }

    @Test
    fun `wrong password records LOGIN_FAILED with the attempted login as subject`() {
        clearEvents()

        assertEquals(401, get(path, wrong).statusCode())

        val event = events().single()
        assertEquals("LOGIN_FAILED", event["ACTION"])
        assertEquals(ivan, event["SUBJECT"])
        assertEquals(path, event["TARGET"])
        assertEquals(path, event["PATH"])
    }

    @Test
    fun `request without credentials records LOGIN_FAILED with Anonymous subject`() {
        clearEvents()

        assertEquals(401, get(path).statusCode())

        assertEquals("Anonymous", events().single()["SUBJECT"])
        assertEquals("LOGIN_FAILED", events().single()["ACTION"])
    }

    @Test
    fun `undecodable Authorization header records LOGIN_FAILED with Anonymous subject`() {
        clearEvents()

        assertEquals(401, get(path, "Basic !!!").statusCode())

        assertEquals("Anonymous", events().single()["SUBJECT"])
    }

    @Test
    fun `unknown user records LOGIN_FAILED with the attempted login and no counter`() {
        clearEvents()

        assertEquals(401, get(path, basic("nobody@acme.com", "no_secret")).statusCode())

        assertEquals("nobody@acme.com", events().single()["SUBJECT"])
        assertEquals(listOf("LOGIN_FAILED"), actions())
    }

    @Test
    fun `five consecutive wrong passwords record LOGIN_FAILED x5, BRUTE_FORCE, LOCK_USER in order`() {
        clearEvents()

        failWrong(5)

        assertEquals(listOf("LOGIN_FAILED", "LOGIN_FAILED", "LOGIN_FAILED", "LOGIN_FAILED", "LOGIN_FAILED", "BRUTE_FORCE", "LOCK_USER"), actions())
        assertTrue(locked(ivan))
    }

    @Test
    fun `BRUTE_FORCE and LOCK_USER carry the user as subject and the request path`() {
        clearEvents()

        failWrong(5)

        val brute = events().single { it["ACTION"] == "BRUTE_FORCE" }
        assertEquals(ivan, brute["SUBJECT"])
        assertEquals(path, brute["TARGET"])
        assertEquals(path, brute["PATH"])
        val lock = events().single { it["ACTION"] == "LOCK_USER" }
        assertEquals(ivan, lock["SUBJECT"])
        assertEquals("Lock user $ivan", lock["TARGET"])
        assertEquals(path, lock["PATH"])
    }

    @Test
    fun `locked user with correct password gets 401 and LOGIN_FAILED, no further lock events`() {
        failWrong(5)
        clearEvents()

        assertEquals(401, get(path, right).statusCode())

        assertEquals(listOf("LOGIN_FAILED"), actions())
        assertTrue(locked(ivan))
    }

    @Test
    fun `four wrong then correct then four wrong does not lock`() {
        failWrong(4)
        assertEquals(200, get(path, right).statusCode())
        failWrong(4)

        assertFalse(locked(ivan))
        assertFalse(actions().contains("BRUTE_FORCE"))
        assertEquals(4, failed(ivan))
    }

    @Test
    fun `successful login resets the failure counter to zero`() {
        failWrong(3)
        assertEquals(3, failed(ivan))

        assertEquals(200, get(path, right).statusCode())

        assertEquals(0, failed(ivan))
    }

    @Test
    fun `administrator is never locked, BRUTE_FORCE recorded once`() {
        val admin = basic("admin@acme.com", "no_secret")
        clearEvents()

        failWrong(5, admin)

        assertFalse(locked("admin@acme.com"))
        assertEquals(1, actions().count { it == "BRUTE_FORCE" })
        assertFalse(actions().contains("LOCK_USER"))
        assertEquals(200, get("/api/admin/user", basic("admin@acme.com", JOHN_PASSWORD)).statusCode())
    }

    private fun clearEvents() {
        jdbc.update("DELETE FROM security_events")
    }
}
