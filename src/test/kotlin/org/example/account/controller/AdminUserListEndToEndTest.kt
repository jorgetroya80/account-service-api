package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AdminUserListEndToEndTest : ApiEndToEndTest() {

    private val adminAuth = basic("johndoe@acme.com", JOHN_PASSWORD)

    private fun elements(node: tools.jackson.databind.JsonNode) = (0 until node.size()).map { node.get(it) }

    /** Admin johndoe (first signup), user ivanivanov, accountant maryroe. Ids ascend in that order. */
    private fun seedThree() {
        signupJohn()
        postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))
        accountantAuth()
    }

    @Test
    fun `admin gets every user sorted by id ascending`() {
        seedThree()

        val response = get("/api/admin/user", adminAuth)

        assertEquals(200, response.statusCode())
        val items = elements(json.readTree(response.body()))
        assertEquals(3, items.size)
        val emails = items.map { it.get("email").asString() }
        assertEquals(listOf("johndoe@acme.com", "ivanivanov@acme.com", "maryroe@acme.com"), emails)
        val ids = items.map { it.get("id").asLong() }
        assertEquals(ids.sorted(), ids)
    }

    @Test
    fun `each item has exactly id name lastname email roles and no password`() {
        seedThree()

        val items = elements(json.readTree(get("/api/admin/user", adminAuth).body()))

        items.forEach {
            assertEquals(setOf("id", "name", "lastname", "email", "roles"), it.propertyNames().toList().toSet())
            assertFalse(it.toString().contains("password", ignoreCase = true))
        }
    }

    @Test
    fun `roles are listed sorted ascending`() {
        seedThree()

        val items = elements(json.readTree(get("/api/admin/user", adminAuth).body()))

        val maryRoles = elements(items[2].get("roles")).map { it.asString() }
        assertEquals(listOf("ROLE_ACCOUNTANT", "ROLE_USER"), maryRoles)
        assertEquals(listOf("ROLE_ADMINISTRATOR"), elements(items[0].get("roles")).map { it.asString() })
    }

    @Test
    fun `user role gets 403 with contract body`() {
        seedThree()

        val response = get("/api/admin/user", basic("ivanivanov@acme.com", JOHN_PASSWORD))

        assertEquals(403, response.statusCode())
        assertEquals("Access Denied!", parse(response.body())["message"])
    }

    @Test
    fun `anonymous gets 401`() {
        seedThree()

        assertEquals(401, get("/api/admin/user").statusCode())
    }
}
