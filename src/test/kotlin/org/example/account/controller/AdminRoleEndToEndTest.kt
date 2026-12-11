package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AdminRoleEndToEndTest : ApiEndToEndTest() {

    private val adminAuth = basic("johndoe@acme.com", JOHN_PASSWORD)
    private val ivanAuth = basic("ivanivanov@acme.com", JOHN_PASSWORD)
    private val path = "/api/admin/user/role"

    /** Admin johndoe, user ivanivanov (ROLE_USER), accountant maryroe (ROLE_ACCOUNTANT + ROLE_USER). */
    private fun seed() {
        signupJohn()
        postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))
        accountantAuth()
    }

    private fun change(user: String, role: String, operation: String, auth: String = adminAuth) =
        put(path, """{"user": "$user", "role": "$role", "operation": "$operation"}""", auth)

    private fun assertError(response: java.net.http.HttpResponse<String>, status: Int, message: String) {
        assertEquals(status, response.statusCode())
        val body = parse(response.body())
        assertEquals(message, body["message"])
        assertEquals(path, body["path"])
    }

    @Test
    fun `grant accountant to user returns 200 with roles sorted`() {
        seed()

        val response = change("ivanivanov@acme.com", "ACCOUNTANT", "GRANT")

        assertEquals(200, response.statusCode())
        val body = parse(response.body())
        assertEquals("ivanivanov@acme.com", body["email"])
        assertEquals(listOf("ROLE_ACCOUNTANT", "ROLE_USER"), body["roles"])
    }

    @Test
    fun `remove accountant from accountant returns 200 with ROLE_USER left`() {
        seed()

        val response = change("maryroe@acme.com", "ACCOUNTANT", "REMOVE")

        assertEquals(200, response.statusCode())
        assertEquals(listOf("ROLE_USER"), parse(response.body())["roles"])
    }

    @Test
    fun `remove user role from accountant is allowed while accountant role remains`() {
        seed()

        val response = change("maryroe@acme.com", "USER", "REMOVE")

        assertEquals(200, response.statusCode())
        assertEquals(listOf("ROLE_ACCOUNTANT"), parse(response.body())["roles"])
    }

    @Test
    fun `granting a held role changes nothing and returns 200`() {
        seed()

        val response = change("ivanivanov@acme.com", "USER", "GRANT")

        assertEquals(200, response.statusCode())
        assertEquals(listOf("ROLE_USER"), parse(response.body())["roles"])
    }

    @Test
    fun `unknown user returns 404 even when the role change is otherwise invalid`() {
        seed()

        assertError(change("nobody@acme.com", "ADMINISTRATOR", "GRANT"), 404, "User not found!")
    }

    @Test
    fun `unknown role returns 404 Role not found`() {
        seed()

        assertError(change("ivanivanov@acme.com", "BOSS", "GRANT"), 404, "Role not found!")
    }

    @Test
    fun `operation other than GRANT or REMOVE returns 400 malformed body`() {
        seed()

        assertError(change("ivanivanov@acme.com", "ACCOUNTANT", "DELETE"), 400, "Malformed request body!")
    }

    @Test
    fun `grant ADMINISTRATOR to the administrator returns 400`() {
        seed()

        assertError(change("johndoe@acme.com", "ADMINISTRATOR", "GRANT"), 400, "Can't grant ADMINISTRATOR role!")
    }

    @Test
    fun `grant ADMINISTRATOR to a business user returns 400 Can't grant`() {
        seed()

        assertError(change("ivanivanov@acme.com", "ADMINISTRATOR", "GRANT"), 400, "Can't grant ADMINISTRATOR role!")
    }

    @Test
    fun `grant USER to the administrator returns 400 combine message`() {
        seed()

        assertError(
            change("johndoe@acme.com", "USER", "GRANT"),
            400,
            "The user cannot combine administrative and business roles!",
        )
    }

    @Test
    fun `POST on role endpoint is denied by default for the administrator`() {
        seed()

        val response = post(path, """{"user": "ivanivanov@acme.com", "role": "ACCOUNTANT", "operation": "GRANT"}""", adminAuth)

        assertEquals(403, response.statusCode())
    }

    @Test
    fun `remove ADMINISTRATOR from the administrator returns 400`() {
        seed()

        assertError(change("johndoe@acme.com", "ADMINISTRATOR", "REMOVE"), 400, "Can't remove ADMINISTRATOR role!")
    }

    @Test
    fun `remove a role the user does not have returns 400`() {
        seed()

        assertError(change("ivanivanov@acme.com", "ACCOUNTANT", "REMOVE"), 400, "The user does not have a role!")
    }

    @Test
    fun `remove the only role returns 400`() {
        seed()

        assertError(
            change("ivanivanov@acme.com", "USER", "REMOVE"),
            400,
            "The user must have at least one role!",
        )
    }

    @Test
    fun `grant business role to administrator returns 400 combine message`() {
        seed()

        assertError(
            change("johndoe@acme.com", "ACCOUNTANT", "GRANT"),
            400,
            "The user cannot combine administrative and business roles!",
        )
    }

    @Test
    fun `grant user role to administrator returns 400 combine message`() {
        seed()

        assertError(
            change("johndoe@acme.com", "USER", "GRANT"),
            400,
            "The user cannot combine administrative and business roles!",
        )
    }

    @Test
    fun `user calling role change gets 403`() {
        seed()

        val response = change("ivanivanov@acme.com", "ACCOUNTANT", "GRANT", auth = ivanAuth)

        assertEquals(403, response.statusCode())
        assertEquals("Access Denied!", parse(response.body())["message"])
    }
}
