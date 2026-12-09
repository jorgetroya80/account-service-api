package org.example.account

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Base64


@SpringBootTest(webEnvironment = RANDOM_PORT)
abstract class ApiEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    protected lateinit var jdbc: JdbcTemplate

    protected val client: HttpClient = HttpClient.newHttpClient()
    protected val json = JsonMapper.builder().build()

    @BeforeEach
    fun clearUsers() {
        jdbc.update("DELETE FROM users")
    }

    protected fun send(request: HttpRequest): HttpResponse<String> =
        client.send(request, HttpResponse.BodyHandlers.ofString())

    protected fun postSignup(body: String): HttpResponse<String> =
        send(
            HttpRequest.newBuilder(URI.create("http://localhost:$port/api/auth/signup"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build(),
        )

    protected fun get(path: String, authorization: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
        if (authorization != null) builder.header("Authorization", authorization)
        return send(builder.GET().build())
    }

    protected fun parse(body: String): Map<*, *> = json.readValue(body, Map::class.java)

    protected fun basic(login: String, password: String): String =
        "Basic " + Base64.getEncoder().encodeToString("$login:$password".toByteArray())

    protected fun signupJohn(email: String = "JohnDoe@acme.com") =
        postSignup(
            """
            {
               "name": "John",
               "lastname": "Doe",
               "email": "$email",
               "password": "secret"
            }
            """,
        )

    protected companion object {
        const val PAYMENT_PATH = "/api/empl/payment"
    }
}
