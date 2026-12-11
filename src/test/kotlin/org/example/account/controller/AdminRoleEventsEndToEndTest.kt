package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AdminRoleEventsEndToEndTest : ApiEndToEndTest() {

    private val adminAuth = basic("johndoe@acme.com", JOHN_PASSWORD)

    /** Admin johndoe, user ivanivanov (ROLE_USER), accountant maryroe (ROLE_ACCOUNTANT + ROLE_USER). */
    @BeforeEach
    fun seed() {
        signupJohn()
        postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))
        accountantAuth()
        jdbc.update("DELETE FROM security_events")
    }

    private fun roleEvents(): List<Map<String, Any?>> =
        jdbc.queryForList("SELECT action, subject, target, path FROM security_events WHERE action IN ('GRANT_ROLE', 'REMOVE_ROLE') ORDER BY id")

    private fun change(user: String, role: String, operation: String) =
        put("/api/admin/user/role", """{"user": "$user", "role": "$role", "operation": "$operation"}""", adminAuth)

    @Test
    fun `grant ACCOUNTANT records GRANT_ROLE with admin subject and role text`() {
        assertEquals(200, change("ivanivanov@acme.com", "ACCOUNTANT", "GRANT").statusCode())

        val event = roleEvents().single()
        assertEquals("GRANT_ROLE", event["ACTION"])
        assertEquals("johndoe@acme.com", event["SUBJECT"])
        assertEquals("Grant role ACCOUNTANT to ivanivanov@acme.com", event["TARGET"])
        assertEquals("/api/admin/user/role", event["PATH"])
    }

    @Test
    fun `remove ACCOUNTANT records REMOVE_ROLE`() {
        assertEquals(200, change("maryroe@acme.com", "ACCOUNTANT", "REMOVE").statusCode())

        val event = roleEvents().single()
        assertEquals("REMOVE_ROLE", event["ACTION"])
        assertEquals("johndoe@acme.com", event["SUBJECT"])
        assertEquals("Remove role ACCOUNTANT from maryroe@acme.com", event["TARGET"])
        assertEquals("/api/admin/user/role", event["PATH"])
    }

    @Test
    fun `granting a role already held records no event`() {
        assertEquals(200, change("ivanivanov@acme.com", "USER", "GRANT").statusCode())

        assertEquals(0, roleEvents().size)
    }

    @Test
    fun `rejected grant of ADMINISTRATOR records no event`() {
        assertEquals(400, change("ivanivanov@acme.com", "ADMINISTRATOR", "GRANT").statusCode())

        assertEquals(0, roleEvents().size)
    }

    @Test
    fun `rejected remove of a role not held records no event`() {
        assertEquals(400, change("ivanivanov@acme.com", "ACCOUNTANT", "REMOVE").statusCode())

        assertEquals(0, roleEvents().size)
    }

    @Test
    fun `grant AUDITOR to a business user returns 200 and records GRANT_ROLE`() {
        val response = change("ivanivanov@acme.com", "AUDITOR", "GRANT")

        assertEquals(200, response.statusCode())
        assertEquals(listOf("ROLE_AUDITOR", "ROLE_USER"), parse(response.body())["roles"])
        assertEquals("Grant role AUDITOR to ivanivanov@acme.com", roleEvents().single()["TARGET"])
    }

    @Test
    fun `grant AUDITOR to the administrator returns 400 combine message and records no event`() {
        val response = change("johndoe@acme.com", "AUDITOR", "GRANT")

        assertEquals(400, response.statusCode())
        assertEquals("The user cannot combine administrative and business roles!", parse(response.body())["message"])
        assertEquals(0, roleEvents().size)
    }
}
