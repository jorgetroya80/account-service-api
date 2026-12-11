package org.example.account.support

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.example.account.repository.RoleRepository
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import kotlin.test.assertEquals
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Base64

/**
 * Base for end-to-end tests. Runs against the real H2 file database and
 * clears the `users` table before each test so runs stay independent.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
abstract class ApiEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    protected lateinit var jdbc: JdbcTemplate

    @Autowired
    protected lateinit var roles: RoleRepository

    protected val client: HttpClient = TlsTestClient.httpClient()
    protected val json = JsonMapper.builder().build()

    /** payrolls first: it references users via foreign key. */
    @BeforeEach
    fun clearUsers() {
        jdbc.update("DELETE FROM payrolls")
        jdbc.update("DELETE FROM users")
    }

    protected fun payrollCount(): Int =
        jdbc.queryForObject("SELECT COUNT(*) FROM payrolls", Int::class.java)!!

    protected fun postPayments(body: String, authorization: String = accountantAuth()): HttpResponse<String> =
        send(
            HttpRequest.newBuilder(URI.create("https://localhost:$port/api/acct/payments"))
                .header("Content-Type", "application/json")
                .header("Authorization", authorization)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build(),
        )

    protected fun putPayments(body: String, authorization: String = accountantAuth()): HttpResponse<String> =
        send(
            HttpRequest.newBuilder(URI.create("https://localhost:$port/api/acct/payments"))
                .header("Content-Type", "application/json")
                .header("Authorization", authorization)
                .PUT(HttpRequest.BodyPublishers.ofString(body))
                .build(),
        )

    /** Admin is the first registered user. Creates one only when no user exists. */
    protected fun ensureAdmin() {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM users", Int::class.java) == 0) {
            postSignup(signupBody(ADMIN_EMAIL, JOHN_PASSWORD, name = "Admin", lastname = "Root"))
        }
    }

    /** Basic auth for the Accountant fixture; created and granted ACCOUNTANT on first use per test. */
    protected fun accountantAuth(): String {
        ensureAdmin()
        val exists = jdbc.queryForObject(
            "SELECT COUNT(*) FROM users WHERE email = ?", Int::class.java, ACCOUNTANT_EMAIL,
        ) == 1
        if (!exists) {
            assertEquals(200, postSignup(signupBody(ACCOUNTANT_EMAIL, JOHN_PASSWORD, "Mary", "Roe")).statusCode())
            val userId = jdbc.queryForObject(
                "SELECT id FROM users WHERE email = ?", Long::class.java, ACCOUNTANT_EMAIL,
            )!!
            roles.grant(userId, roles.idByName("ROLE_ACCOUNTANT")!!)
        }
        return basic(ACCOUNTANT_EMAIL, JOHN_PASSWORD)
    }

    protected fun send(request: HttpRequest): HttpResponse<String> =
        client.send(request, HttpResponse.BodyHandlers.ofString())

    protected fun postSignup(body: String): HttpResponse<String> =
        send(
            HttpRequest.newBuilder(URI.create("https://localhost:$port/api/auth/signup"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build(),
        )

    protected fun postChangePass(body: String, authorization: String?): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("https://localhost:$port/api/auth/changepass"))
            .header("Content-Type", "application/json")
        if (authorization != null) builder.header("Authorization", authorization)
        return send(builder.POST(HttpRequest.BodyPublishers.ofString(body)).build())
    }

    protected fun post(path: String, body: String, authorization: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("https://localhost:$port$path"))
            .header("Content-Type", "application/json")
        if (authorization != null) builder.header("Authorization", authorization)
        return send(builder.POST(HttpRequest.BodyPublishers.ofString(body)).build())
    }

    protected fun put(path: String, body: String, authorization: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("https://localhost:$port$path"))
            .header("Content-Type", "application/json")
        if (authorization != null) builder.header("Authorization", authorization)
        return send(builder.PUT(HttpRequest.BodyPublishers.ofString(body)).build())
    }

    protected fun delete(path: String, authorization: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("https://localhost:$port$path"))
        if (authorization != null) builder.header("Authorization", authorization)
        return send(builder.DELETE().build())
    }

    protected fun get(path: String, authorization: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("https://localhost:$port$path"))
        if (authorization != null) builder.header("Authorization", authorization)
        return send(builder.GET().build())
    }

    protected fun parse(body: String): Map<*, *> = json.readValue(body, Map::class.java)

    protected fun basic(login: String, password: String): String =
        "Basic " + Base64.getEncoder().encodeToString("$login:$password".toByteArray())

    protected fun signupBody(
        email: String,
        password: String,
        name: String = "John",
        lastname: String = "Doe",
    ): String =
        """
        {
           "name": "$name",
           "lastname": "$lastname",
           "email": "$email",
           "password": "$password"
        }
        """

    protected fun signupJohn(email: String = "JohnDoe@acme.com") =
        postSignup(signupBody(email, JOHN_PASSWORD))

    /** John as a plain User: an admin is created first so John is not the first (Administrator) user. */
    protected fun signupJohnAsUser(email: String = "JohnDoe@acme.com") {
        ensureAdmin()
        assertEquals(200, signupJohn(email).statusCode())
    }

    protected companion object {
        const val PAYMENT_PATH = "/api/empl/payment"
        const val ADMIN_EMAIL = "admin@acme.com"
        const val ACCOUNTANT_EMAIL = "maryroe@acme.com"

        /** 12+ chars, not breached. Used as John's password in every fixture. */
        const val JOHN_PASSWORD = "B3Fagws6zcBa"
    }
}
