package org.example.account.repository

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest
class SecurityEventRepositoryTest {

    @Autowired
    private lateinit var events: SecurityEventRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @BeforeEach
    fun setUp() = clear()

    @AfterEach
    fun tearDown() = clear()

    private fun clear() {
        jdbc.update("DELETE FROM security_events")
    }

    @Test
    fun `empty table lists nothing`() {
        assertEquals(emptyList(), events.findAllAscending())
    }

    @Test
    fun `inserted events are listed in ascending id order with every field`() {
        val first = Instant.parse("2026-12-11T10:15:30Z")
        val second = Instant.parse("2026-12-11T10:16:00Z")
        val firstId = events.insert(first, "CREATE_USER", "Anonymous", "johndoe@acme.com", "/api/auth/signup")
        val secondId = events.insert(second, "LOGIN_FAILED", "maxmustermann@acme.com", "/api/empl/payment", "/api/empl/payment")

        val listed = events.findAllAscending()

        assertEquals(listOf(firstId, secondId), listed.map { it.id })
        assertTrue(firstId < secondId)
        val row = listed[0]
        assertEquals(first, row.date)
        assertEquals("CREATE_USER", row.action)
        assertEquals("Anonymous", row.subject)
        assertEquals("johndoe@acme.com", row.target)
        assertEquals("/api/auth/signup", row.path)
    }

    @Test
    fun `date round-trips as an instant`() {
        val at = Instant.parse("2026-12-11T23:59:59.123456Z")
        events.insert(at, "ACCESS_DENIED", "ivanivanov@acme.com", "/api/admin/user", "/api/admin/user")

        assertEquals(at, events.findAllAscending().single().date)
    }
}
