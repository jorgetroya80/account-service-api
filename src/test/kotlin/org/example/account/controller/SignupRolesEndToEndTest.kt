package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SignupRolesEndToEndTest : ApiEndToEndTest() {

    private fun rolesOf(body: String): List<*> = parse(body)["roles"] as List<*>

    private fun administratorCount(): Int =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM user_roles ur JOIN roles r ON r.id = ur.role_id " +
                "WHERE r.name = 'ROLE_ADMINISTRATOR'",
            Int::class.java,
        )!!

    @Test
    fun `first registered user becomes ROLE_ADMINISTRATOR`() {
        val response = signupJohn()

        assertEquals(200, response.statusCode())
        assertEquals(listOf("ROLE_ADMINISTRATOR"), rolesOf(response.body()))
    }

    @Test
    fun `later registered users get ROLE_USER`() {
        signupJohn()

        val response = postSignup(signupBody("ivanivanov@acme.com", JOHN_PASSWORD, name = "Ivan", lastname = "Ivanov"))

        assertEquals(200, response.statusCode())
        assertEquals(listOf("ROLE_USER"), rolesOf(response.body()))
    }

    @Test
    fun `signup response has exactly id, name, lastname, email and roles`() {
        val body = parse(signupJohn().body())

        assertEquals(setOf("id", "name", "lastname", "email", "roles"), body.keys)
        assertNotNull(body["id"])
    }

    @Test
    fun `roles in the request body are ignored`() {
        signupJohn()
        val body = """
            {
               "name": "Ivan",
               "lastname": "Ivanov",
               "email": "ivanivanov@acme.com",
               "password": "$JOHN_PASSWORD",
               "roles": ["ROLE_ADMINISTRATOR", "ROLE_ACCOUNTANT"]
            }
        """

        val response = postSignup(body)

        assertEquals(200, response.statusCode())
        assertEquals(listOf("ROLE_USER"), rolesOf(response.body()))
        assertEquals(1, administratorCount())
    }

    @Test
    fun `duplicate email is rejected and does not create a second administrator`() {
        signupJohn()

        val response = signupJohn()

        assertEquals(400, response.statusCode())
        assertEquals(1, administratorCount())
    }

    @Test
    fun `concurrent first registrations create exactly one administrator`() {
        val pool = Executors.newFixedThreadPool(2)
        val start = CountDownLatch(1)
        try {
            val futures = listOf("first@acme.com", "second@acme.com").map { email ->
                pool.submit<Int> {
                    start.await()
                    postSignup(signupBody(email, JOHN_PASSWORD)).statusCode()
                }
            }
            start.countDown()
            val statuses = futures.map { it.get(60, TimeUnit.SECONDS) }

            assertEquals(listOf(200, 200), statuses)
            assertEquals(1, administratorCount())
        } finally {
            pool.shutdownNow()
        }
    }
}
