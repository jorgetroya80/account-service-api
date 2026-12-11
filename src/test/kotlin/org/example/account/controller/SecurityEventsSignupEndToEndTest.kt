package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SecurityEventsSignupEndToEndTest : ApiEndToEndTest() {

    private val newPassword = "bZPGqH7fTJWW"

    @BeforeEach
    fun clearEvents() {
        jdbc.update("DELETE FROM security_events")
    }

    private fun eventsWhere(action: String): List<Map<String, Any?>> =
        jdbc.queryForList("SELECT * FROM security_events WHERE action = ? ORDER BY id", action)

    private fun changeBody(password: String): String = """{"new_password": "$password"}"""

    @Test
    fun `signup records one CREATE_USER with Anonymous subject`() {
        assertEquals(200, postSignup(signupBody("johndoe@acme.com", JOHN_PASSWORD)).statusCode())

        val events = eventsWhere("CREATE_USER")
        assertEquals(1, events.size)
        val event = events.single()
        assertEquals("Anonymous", event["SUBJECT"])
        assertEquals("johndoe@acme.com", event["TARGET"])
        assertEquals("/api/auth/signup", event["PATH"])
    }

    @Test
    fun `mixed-case signup records CREATE_USER with the lowercase email as target`() {
        assertEquals(200, postSignup(signupBody("JohnDoe@acme.com", JOHN_PASSWORD)).statusCode())

        assertEquals("johndoe@acme.com", eventsWhere("CREATE_USER").single()["TARGET"])
    }

    @Test
    fun `duplicate signup records no event`() {
        signupJohn("johndoe@acme.com")
        clearEvents()

        assertEquals(400, postSignup(signupBody("johndoe@acme.com", JOHN_PASSWORD)).statusCode())

        assertEquals(0, eventsWhere("CREATE_USER").size)
    }

    @Test
    fun `changepass records CHANGE_PASSWORD with the user as subject and object`() {
        signupJohnAsUser()

        val response = postChangePass(changeBody(newPassword), basic("johndoe@acme.com", JOHN_PASSWORD))

        assertEquals(200, response.statusCode())
        val events = eventsWhere("CHANGE_PASSWORD")
        assertEquals(1, events.size)
        val event = events.single()
        assertEquals("johndoe@acme.com", event["SUBJECT"])
        assertEquals("johndoe@acme.com", event["TARGET"])
        assertEquals("/api/auth/changepass", event["PATH"])
    }

    @Test
    fun `wrong current password records no CHANGE_PASSWORD`() {
        signupJohnAsUser()

        val response = postChangePass(changeBody(newPassword), basic("johndoe@acme.com", "no_secret"))

        assertEquals(401, response.statusCode())
        assertEquals(0, eventsWhere("CHANGE_PASSWORD").size)
    }
}
