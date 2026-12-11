package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AdminDeleteUserEndToEndTest : ApiEndToEndTest() {

    private val adminAuth = basic("johndoe@acme.com", JOHN_PASSWORD)
    private val ivanAuth = basic("ivanivanov@acme.com", JOHN_PASSWORD)
    private val maryAuth = basic("maryroe@acme.com", JOHN_PASSWORD)

    /** Admin johndoe, user ivanivanov (with one payroll), accountant maryroe. */
    private fun seed() {
        signupJohn()
        postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))
        assertEquals(
            200,
            postPayments("""[{"employee": "ivanivanov@acme.com", "period": "01-2021", "salary": 100}]""").statusCode(),
        )
        accountantAuth()
    }

    private fun userCount(email: String): Int =
        jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Int::class.java, email)!!

    @Test
    fun `admin deletes an accountant and gets 200 with contract body`() {
        seed()

        val response = delete("/api/admin/user/maryroe@acme.com", adminAuth)

        assertEquals(200, response.statusCode())
        val body = parse(response.body())
        assertEquals("maryroe@acme.com", body["user"])
        assertEquals("Deleted successfully!", body["status"])
        assertEquals(0, userCount("maryroe@acme.com"))
    }

    @Test
    fun `deleted user credentials stop working`() {
        seed()
        assertEquals(200, delete("/api/admin/user/maryroe@acme.com", adminAuth).statusCode())

        assertEquals(401, get("/api/empl/payment", maryAuth).statusCode())
    }

    @Test
    fun `deleting a user removes their payrolls and roles`() {
        seed()
        assertEquals(1, payrollCount())

        assertEquals(200, delete("/api/admin/user/ivanivanov@acme.com", adminAuth).statusCode())

        assertEquals(0, payrollCount())
        assertEquals(0, userCount("ivanivanov@acme.com"))
        val orphanRoles = jdbc.queryForObject(
            "SELECT COUNT(*) FROM user_roles ur WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.id = ur.user_id)",
            Int::class.java,
        )
        assertEquals(0, orphanRoles)
    }

    @Test
    fun `email in path is matched case-insensitively`() {
        seed()

        val response = delete("/api/admin/user/MARYROE@ACME.COM", adminAuth)

        assertEquals(200, response.statusCode())
        assertEquals("maryroe@acme.com", parse(response.body())["user"])
        assertEquals(0, userCount("maryroe@acme.com"))
    }

    @Test
    fun `admin cannot delete self and gets 400 with contract body`() {
        seed()

        val response = delete("/api/admin/user/johndoe@acme.com", adminAuth)

        assertEquals(400, response.statusCode())
        val body = parse(response.body())
        assertEquals("Can't remove ADMINISTRATOR role!", body["message"])
        assertEquals("/api/admin/user/johndoe@acme.com", body["path"])
        assertEquals(1, userCount("johndoe@acme.com"))
    }

    @Test
    fun `unknown email returns 404 User not found`() {
        seed()

        val response = delete("/api/admin/user/nobody@acme.com", adminAuth)

        assertEquals(404, response.statusCode())
        val body = parse(response.body())
        assertEquals("User not found!", body["message"])
        assertEquals("/api/admin/user/nobody@acme.com", body["path"])
    }

    @Test
    fun `accountant calling delete gets 403`() {
        seed()

        assertEquals(403, delete("/api/admin/user/ivanivanov@acme.com", maryAuth).statusCode())
        assertEquals(1, userCount("ivanivanov@acme.com"))
    }

    @Test
    fun `user calling delete gets 403`() {
        seed()

        assertEquals(403, delete("/api/admin/user/maryroe@acme.com", ivanAuth).statusCode())
        assertEquals(1, userCount("maryroe@acme.com"))
    }

    private fun deleteEvents(): List<Map<String, Any?>> =
        jdbc.queryForList("SELECT action, subject, target, path FROM security_events WHERE action = 'DELETE_USER' ORDER BY id")

    @Test
    fun `delete records DELETE_USER with admin subject, deleted email as target, and request path`() {
        seed()
        jdbc.update("DELETE FROM security_events")

        assertEquals(200, delete("/api/admin/user/ivanivanov@acme.com", adminAuth).statusCode())

        val event = deleteEvents().single()
        assertEquals("johndoe@acme.com", event["SUBJECT"])
        assertEquals("ivanivanov@acme.com", event["TARGET"])
        assertEquals("/api/admin/user/ivanivanov@acme.com", event["PATH"])
    }

    @Test
    fun `rejected self-delete records no DELETE_USER`() {
        seed()
        jdbc.update("DELETE FROM security_events")

        assertEquals(400, delete("/api/admin/user/johndoe@acme.com", adminAuth).statusCode())

        assertEquals(0, deleteEvents().size)
    }

    @Test
    fun `unknown user records no DELETE_USER`() {
        seed()
        jdbc.update("DELETE FROM security_events")

        assertEquals(404, delete("/api/admin/user/nobody@acme.com", adminAuth).statusCode())

        assertEquals(0, deleteEvents().size)
    }
}
