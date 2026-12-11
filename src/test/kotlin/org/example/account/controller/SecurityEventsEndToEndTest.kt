package org.example.account.controller

import org.example.account.repository.RoleRepository
import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SecurityEventsEndToEndTest : ApiEndToEndTest() {

    @Autowired
    private lateinit var roleRepo: RoleRepository

    private val auditorAuth = basic("auditor@acme.com", JOHN_PASSWORD)
    private val adminAuth = basic("johndoe@acme.com", JOHN_PASSWORD)
    private val path = "/api/security/events"

    /** Admin johndoe, user ivanivanov, accountant maryroe, auditor auditor@acme.com. */
    @BeforeEach
    fun seed() {
        signupJohn()
        postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))
        accountantAuth()
        postSignup(signupBody("auditor@acme.com", JOHN_PASSWORD, name = "Audrey", lastname = "Audit"))
        val auditorId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long::class.java, "auditor@acme.com")!!
        roleRepo.grant(auditorId, roleRepo.idByName("ROLE_AUDITOR")!!)
        jdbc.update("DELETE FROM security_events")
    }

    private fun accessDeniedCount(): Int =
        jdbc.queryForObject("SELECT COUNT(*) FROM security_events WHERE action = 'ACCESS_DENIED'", Int::class.java)!!

    @Test
    fun `auditor gets events as an array with exactly the spec fields`() {
        postSignup(signupBody("petrpetrov@acme.com", JOHN_PASSWORD))
        jdbc.update("DELETE FROM security_events WHERE action <> 'CREATE_USER'")

        val response = get(path, auditorAuth)

        assertEquals(200, response.statusCode())
        val items = json.readTree(response.body())
        assertEquals(1, items.size())
        val item = items.get(0)
        assertEquals(setOf("id", "date", "action", "subject", "object", "path"), item.propertyNames().toList().toSet())
        assertEquals("CREATE_USER", item.get("action").asString())
        assertEquals("Anonymous", item.get("subject").asString())
        assertEquals("petrpetrov@acme.com", item.get("object").asString())
        assertEquals("/api/auth/signup", item.get("path").asString())
        assertTrue(Instant.parse(item.get("date").asString()).isBefore(Instant.now().plusSeconds(1)))
    }

    @Test
    fun `events are returned in ascending id order`() {
        postSignup(signupBody("petrpetrov@acme.com", JOHN_PASSWORD))
        assertEquals(401, get("/api/empl/payment", basic("petrpetrov@acme.com", "no_secret")).statusCode())
        assertEquals(401, get("/api/empl/payment", basic("petrpetrov@acme.com", "no_secret")).statusCode())

        val items = json.readTree(get(path, auditorAuth).body())

        val ids = (0 until items.size()).map { items.get(it).get("id").asLong() }
        assertEquals(ids.sorted(), ids)
        val actions = (0 until items.size()).map { items.get(it).get("action").asString() }
        assertEquals(listOf("CREATE_USER", "LOGIN_FAILED", "LOGIN_FAILED"), actions.drop(actions.size - 3))
    }

    @Test
    fun `auditor gets events with a trailing slash`() {
        assertEquals(200, get("/api/security/events/", auditorAuth).statusCode())
    }

    @Test
    fun `no events returns an empty JSON array`() {
        val response = get(path, auditorAuth)

        assertEquals(200, response.statusCode())
        assertEquals(0, json.readTree(response.body()).size())
    }

    @Test
    fun `administrator, accountant and user get 403 and ACCESS_DENIED is recorded`() {
        val before = accessDeniedCount()

        assertEquals(403, get(path, adminAuth).statusCode())
        assertEquals(403, get(path, basic("maryroe@acme.com", JOHN_PASSWORD)).statusCode())
        assertEquals(403, get(path, basic("ivanivanov@acme.com", JOHN_PASSWORD)).statusCode())

        assertEquals(before + 3, accessDeniedCount())
    }

    @Test
    fun `anonymous gets 401`() {
        assertEquals(401, get(path).statusCode())
    }
}
