package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AccessDeniedEventsEndToEndTest : ApiEndToEndTest() {

    @BeforeEach
    fun clearEvents() {
        jdbc.update("DELETE FROM security_events")
    }

    private fun accessDenied(): List<Map<String, Any?>> =
        jdbc.queryForList("SELECT * FROM security_events WHERE action = 'ACCESS_DENIED' ORDER BY id")

    @Test
    fun `user denied on admin route records ACCESS_DENIED with user subject`() {
        signupJohnAsUser()
        postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))
        clearEvents()

        val response = get("/api/admin/user", basic("ivanivanov@acme.com", JOHN_PASSWORD))

        assertEquals(403, response.statusCode())
        val events = accessDenied()
        assertEquals(1, events.size)
        assertEquals("ivanivanov@acme.com", events.single()["SUBJECT"])
        assertEquals("/api/admin/user", events.single()["TARGET"])
        assertEquals("/api/admin/user", events.single()["PATH"])
    }

    @Test
    fun `anonymous request gets 401 and records no ACCESS_DENIED`() {
        signupJohnAsUser()
        clearEvents()

        assertEquals(401, get("/api/admin/user").statusCode())

        assertEquals(0, accessDenied().size)
    }
}
