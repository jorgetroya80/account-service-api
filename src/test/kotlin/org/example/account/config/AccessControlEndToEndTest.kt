package org.example.account.config

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@SpringBootTest(webEnvironment = RANDOM_PORT)
class AccessControlEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    private val client = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .build()

    @ParameterizedTest(name = "anonymous {0} {1} is rejected with 401")
    @CsvSource(
        "POST, /api/auth/changepass",
        "GET, /api/empl/payment",
        "GET, /api/admin/user",
        "DELETE, /api/admin/user",
        "PUT, /api/admin/user/role",
        "GET, /api/unknown",
    )
    fun `every endpoint except signup requires authentication`(method: String, path: String) {
        val request = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
            .header("Content-Type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString("{}"))
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.discarding())

        assertEquals(401, response.statusCode())
    }

    @ParameterizedTest(name = "anonymous {0} {1} is public (not 401 or 403)")
    @CsvSource(
        "POST, /api/acct/payments",
        "PUT, /api/acct/payments",
    )
    fun `payment upload and correction are public`(method: String, path: String) {
        val request = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
            .header("Content-Type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString("{}"))
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.discarding())

        assertNotEquals(401, response.statusCode())
        assertNotEquals(403, response.statusCode())
    }

    @ParameterizedTest(name = "anonymous {0} /api/auth/signup is rejected with 405")
    @CsvSource("GET", "PUT", "DELETE", "PATCH")
    fun `signup accepts only POST`(method: String) {
        val request = HttpRequest.newBuilder(URI.create("http://localhost:$port/api/auth/signup"))
            .header("Content-Type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString("{}"))
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.discarding())

        assertEquals(405, response.statusCode())
    }
}
