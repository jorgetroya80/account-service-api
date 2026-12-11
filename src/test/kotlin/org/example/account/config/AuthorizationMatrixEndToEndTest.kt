package org.example.account.config

import org.example.account.repository.UserRepository
import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.net.URI
import java.net.http.HttpRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

/**
 * One cell per (endpoint, role) of the task's access matrix.
 * `true` means the role is allowed; the request must not be 401 or 403.
 * `false` means denied: 401 for anonymous, 403 for an authenticated wrong role.
 */
class AuthorizationMatrixEndToEndTest : ApiEndToEndTest() {

    @Autowired
    private lateinit var users: UserRepository

    @LocalServerPort
    private var localPort: Int = 0

    private val adminEmail = "johndoe@acme.com"
    private val userEmail = "ivanivanov@acme.com"
    private val accountantEmail = "maryroe@acme.com"
    private val auditorEmail = "audrey@acme.com"

    @BeforeEach
    fun seedFixtures() {
        val hash = PASSWORD_HASH
        val adminId = users.insert("John", "Doe", adminEmail, hash)
        val userId = users.insert("Ivan", "Ivanov", userEmail, hash)
        val accountantId = users.insert("Mary", "Roe", accountantEmail, hash)
        roles.grant(adminId, roleId("ROLE_ADMINISTRATOR"))
        roles.grant(userId, roleId("ROLE_USER"))
        roles.grant(accountantId, roleId("ROLE_USER"))
        roles.grant(accountantId, roleId("ROLE_ACCOUNTANT"))
        val auditorId = users.insert("Audrey", "Audit", auditorEmail, hash)
        roles.grant(auditorId, roleId("ROLE_AUDITOR"))
    }

    private fun roleId(name: String): Long = assertNotNull(roles.idByName(name))

    private fun call(method: String, path: String, authorization: String?): Int {
        val builder = HttpRequest.newBuilder(URI.create("https://localhost:$localPort$path"))
            .header("Content-Type", "application/json")
        if (authorization != null) builder.header("Authorization", authorization)
        return send(builder.method(method, HttpRequest.BodyPublishers.ofString("{}")).build()).statusCode()
    }

    private fun assertCell(allowed: Boolean, deniedStatus: Int, status: Int) {
        if (allowed) {
            assertNotEquals(401, status)
            assertNotEquals(403, status)
        } else {
            assertEquals(deniedStatus, status)
        }
    }

    @ParameterizedTest(name = "{0} {1} anon={2} user={3} acct={4} admin={5} auditor={6}")
    @CsvSource(
        "POST, /api/auth/signup,                      true,  true,  true,  true,  true",
        "POST, /api/auth/changepass,                  false, true,  true,  true,  false",
        "GET,  /api/empl/payment,                     false, true,  true,  false, false",
        "POST, /api/acct/payments,                    false, false, true,  false, false",
        "PUT,  /api/acct/payments,                    false, false, true,  false, false",
        "GET,  /api/admin/user,                       false, false, false, true,  false",
        "DELETE, /api/admin/user/ivanivanov@acme.com, false, false, false, true,  false",
        "PUT,  /api/admin/user/role,                  false, false, false, true,  false",
        "PUT,  /api/admin/user/access,                false, false, false, true,  false",
        "GET,  /api/security/events,                  false, false, false, false, true",
    )
    fun `every table cell holds`(
        method: String,
        path: String,
        anonymous: Boolean,
        user: Boolean,
        accountant: Boolean,
        admin: Boolean,
        auditor: Boolean,
    ) {
        assertCell(anonymous, 401, call(method, path, null))
        assertCell(user, 403, call(method, path, basic(userEmail, JOHN_PASSWORD)))
        assertCell(accountant, 403, call(method, path, basic(accountantEmail, JOHN_PASSWORD)))
        assertCell(admin, 403, call(method, path, basic(adminEmail, JOHN_PASSWORD)))
        assertCell(auditor, 403, call(method, path, basic(auditorEmail, JOHN_PASSWORD)))
    }

    @Test
    fun `unknown path is denied for every authenticated role`() {
        assertEquals(403, call("GET", "/api/unknown", basic(userEmail, JOHN_PASSWORD)))
        assertEquals(403, call("GET", "/api/unknown", basic(accountantEmail, JOHN_PASSWORD)))
        assertEquals(403, call("GET", "/api/unknown", basic(adminEmail, JOHN_PASSWORD)))
        assertEquals(403, call("GET", "/api/unknown", basic(auditorEmail, JOHN_PASSWORD)))
    }

    @Test
    fun `unknown path is 401 for anonymous`() {
        assertEquals(401, call("GET", "/api/unknown", null))
    }

    @Test
    fun `user calling admin list gets contract 403 body`() {
        val response = get("/api/admin/user", basic(userEmail, JOHN_PASSWORD))
        assertEquals(403, response.statusCode())
        val body = json.readTree(response.body())
        assertEquals("Access Denied!", body.get("message").asString())
        assertEquals("/api/admin/user", body.get("path").asString())
    }

    private companion object {
        /** Hashed once per JVM: BCrypt(13) is slow. */
        val PASSWORD_HASH: String by lazy { BCryptPasswordEncoder(13).encode(JOHN_PASSWORD)!! }
    }
}
