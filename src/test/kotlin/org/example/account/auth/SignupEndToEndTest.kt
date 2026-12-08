package org.example.account.auth

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest(webEnvironment = RANDOM_PORT)
class SignupEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    private val client = HttpClient.newHttpClient()
    private val json = JsonMapper.builder().build()

    private fun postSignup(body: String): HttpResponse<String> =
        client.send(
            HttpRequest.newBuilder(URI.create("http://localhost:$port/api/auth/signup"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build(),
            HttpResponse.BodyHandlers.ofString(),
        )

    private fun parse(body: String): Map<*, *> = json.readValue(body, Map::class.java)

    private fun assertBadRequestBody(response: HttpResponse<String>) {
        assertEquals(400, response.statusCode())
        val body = parse(response.body())
        assertNotNull(body["timestamp"])
        assertEquals(400, body["status"])
        assertEquals("Bad Request", body["error"])
        assertEquals("/api/auth/signup", body["path"])
    }

    @Test
    fun `example 1 - valid signup returns user without password`() {
        val response = postSignup(
            """
            {
               "name": "John",
               "lastname": "Doe",
               "email": "johndoe@acme.com",
               "password": "secret"
            }
            """,
        )

        assertEquals(200, response.statusCode())
        assertEquals(
            mapOf("name" to "John", "lastname" to "Doe", "email" to "johndoe@acme.com"),
            parse(response.body()),
        )
    }

    @Test
    fun `example 2 - missing name returns 400`() {
        val response = postSignup(
            """
            {
               "lastname": "Doe",
               "email": "johndoe@acme.com",
               "password": "secret"
            }
            """,
        )

        assertBadRequestBody(response)
    }

    @Test
    fun `example 3 - non-corporate email returns 400`() {
        val response = postSignup(
            """
            {
               "name": "John",
               "lastname": "Doe",
               "email": "johndoe@google.com",
               "password": "secret"
            }
            """,
        )

        assertBadRequestBody(response)
    }

    @Test
    fun `empty password returns 400`() {
        val response = postSignup(
            """
            {
               "name": "John",
               "lastname": "Doe",
               "email": "johndoe@acme.com",
               "password": ""
            }
            """,
        )

        assertBadRequestBody(response)
    }

    @Test
    fun `malformed json returns 400`() {
        assertBadRequestBody(postSignup("{ not json"))
    }
}
