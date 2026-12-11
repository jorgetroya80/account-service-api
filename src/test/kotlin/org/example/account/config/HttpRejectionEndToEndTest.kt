package org.example.account.config

import org.example.account.support.TlsTestClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.cert.X509Certificate
import javax.naming.ldap.LdapName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = RANDOM_PORT)
class HttpRejectionEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    private val path = "/api/security/events"

    @Test
    fun `plain HTTP does not get an API response`() {
        val request = HttpRequest.newBuilder(URI.create("http://localhost:$port$path")).GET().build()

        val answered = runCatching {
            HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString())
        }.getOrNull()

        assertTrue(answered == null || !answered.body().contains("\"path\":\"$path\""))
    }

    @Test
    fun `HTTPS returns an API response`() {
        val request = HttpRequest.newBuilder(URI.create("https://localhost:$port$path")).GET().build()

        val response = TlsTestClient.httpClient().send(request, HttpResponse.BodyHandlers.ofString())

        assertEquals(401, response.statusCode())
    }

    @Test
    fun `presented server certificate has CN accountant_service`() {
        val request = HttpRequest.newBuilder(URI.create("https://localhost:$port$path")).GET().build()

        val response = TlsTestClient.httpClient().send(request, HttpResponse.BodyHandlers.ofString())

        val peer = response.sslSession().orElseThrow().peerCertificates.first() as X509Certificate
        val cn = LdapName(peer.subjectX500Principal.name).rdns.single { it.type.equals("CN", ignoreCase = true) }.value.toString()
        assertEquals("accountant_service", cn)
    }
}
