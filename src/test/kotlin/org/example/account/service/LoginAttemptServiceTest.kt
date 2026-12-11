package org.example.account.service

import org.example.account.repository.RoleRepository
import org.example.account.repository.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@SpringBootTest
class LoginAttemptServiceTest {

    @Autowired
    private lateinit var attempts: LoginAttemptService

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var roles: RoleRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @BeforeEach
    fun setUp() = clear()

    @AfterEach
    fun tearDown() = clear()

    private fun clear() {
        jdbc.update("DELETE FROM security_events")
        jdbc.update("DELETE FROM payrolls")
        jdbc.update("DELETE FROM users")
    }

    private fun userWithRole(email: String, role: String): Long {
        val id = users.insert("Ivan", "Ivanov", email, "hash")
        roles.grant(id, roles.idByName(role)!!)
        return id
    }

    private fun failed(email: String): Int =
        jdbc.queryForObject("SELECT failed_attempts FROM users WHERE email = ?", Int::class.java, email)!!

    private fun locked(email: String): Boolean =
        jdbc.queryForObject("SELECT locked FROM users WHERE email = ?", Boolean::class.java, email)!!

    @Test
    fun `a failure increments the counter and does not lock below the threshold`() {
        userWithRole("ivanivanov@acme.com", "ROLE_USER")

        attempts.failed("ivanivanov@acme.com", "/api/empl/payment")

        assertEquals(1, failed("ivanivanov@acme.com"))
        assertFalse(locked("ivanivanov@acme.com"))
    }

    @Test
    fun `the fifth failure locks the user`() {
        userWithRole("ivanivanov@acme.com", "ROLE_USER")

        repeat(5) { attempts.failed("ivanivanov@acme.com", "/api/empl/payment") }

        assertTrue(locked("ivanivanov@acme.com"))
    }

    @Test
    fun `success resets the counter`() {
        userWithRole("ivanivanov@acme.com", "ROLE_USER")
        repeat(3) { attempts.failed("ivanivanov@acme.com", "/api/empl/payment") }

        attempts.succeeded("ivanivanov@acme.com")

        assertEquals(0, failed("ivanivanov@acme.com"))
    }

    @Test
    fun `administrator at the threshold is not locked`() {
        userWithRole("johndoe@acme.com", "ROLE_ADMINISTRATOR")

        repeat(5) { attempts.failed("johndoe@acme.com", "/api/empl/payment") }

        assertFalse(locked("johndoe@acme.com"))
    }

    @Test
    fun `unknown login records LOGIN_FAILED only`() {
        attempts.failed("nobody@acme.com", "/api/empl/payment")

        assertEquals(
            listOf("LOGIN_FAILED"),
            jdbc.queryForList("SELECT action FROM security_events").map { it["ACTION"] },
        )
    }

    @Test
    fun `missing login records Anonymous LOGIN_FAILED`() {
        attempts.failed(null, "/api/empl/payment")

        val row = jdbc.queryForMap("SELECT action, subject FROM security_events")
        assertEquals("LOGIN_FAILED", row["ACTION"])
        assertEquals("Anonymous", row["SUBJECT"])
    }
}
