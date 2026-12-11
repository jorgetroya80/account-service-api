package org.example.account.service

import org.example.account.repository.SecurityEventRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.AuthorityUtils
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest
class SecurityEventServiceTest {

    @Autowired
    private lateinit var service: SecurityEventService

    @Autowired
    private lateinit var events: SecurityEventRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @BeforeEach
    fun setUp() {
        jdbc.update("DELETE FROM security_events")
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
        RequestContextHolder.resetRequestAttributes()
        jdbc.update("DELETE FROM security_events")
    }

    private fun authenticateAs(login: String) {
        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken(login, "pw", AuthorityUtils.createAuthorityList("ROLE_USER"))
    }

    private fun atRequest(uri: String) {
        RequestContextHolder.setRequestAttributes(ServletRequestAttributes(MockHttpServletRequest("GET", uri).apply { requestURI = uri }))
    }

    private fun onlyEvent() = events.findAllAscending().single()

    @Test
    fun `subject is the authenticated user`() {
        authenticateAs("ivanivanov@acme.com")
        atRequest("/api/acct/payments")

        service.record(SecurityAction.ACCESS_DENIED, "/api/acct/payments")

        assertEquals("ivanivanov@acme.com", onlyEvent().subject)
    }

    @Test
    fun `no authentication gives subject Anonymous`() {
        atRequest("/api/auth/signup")

        service.record(SecurityAction.CREATE_USER, "johndoe@acme.com")

        assertEquals("Anonymous", onlyEvent().subject)
    }

    @Test
    fun `anonymous authentication token gives subject Anonymous`() {
        SecurityContextHolder.getContext().authentication = AnonymousAuthenticationToken(
            "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"),
        )
        atRequest("/api/empl/payment")

        service.record(SecurityAction.LOGIN_FAILED, "/api/empl/payment")

        assertEquals("Anonymous", onlyEvent().subject)
    }

    @Test
    fun `path is the current request URI`() {
        atRequest("/api/admin/user/role")

        service.record(SecurityAction.GRANT_ROLE, "Grant role ACCOUNTANT to ivanivanov@acme.com")

        assertEquals("/api/admin/user/role", onlyEvent().path)
    }

    @Test
    fun `explicit subject overrides the authenticated user`() {
        authenticateAs("johndoe@acme.com")
        atRequest("/api/empl/payment")

        service.record(SecurityAction.LOGIN_FAILED, "/api/empl/payment", subject = "maxmustermann@acme.com")

        val event = onlyEvent()
        assertEquals("maxmustermann@acme.com", event.subject)
        assertEquals("LOGIN_FAILED", event.action)
    }

    @Test
    fun `explicit path is stored when no request is bound`() {
        service.record(SecurityAction.LOGIN_FAILED, "/api/empl/payment", path = "/api/empl/payment")

        assertEquals("/api/empl/payment", onlyEvent().path)
    }

    @Test
    fun `date is the time of recording`() {
        atRequest("/api/auth/signup")
        val before = Instant.now()

        service.record(SecurityAction.CREATE_USER, "johndoe@acme.com")

        val after = Instant.now()
        val date = onlyEvent().date
        assertTrue(!date.isBefore(before.minusMillis(1)) && !date.isAfter(after.plusMillis(1)))
    }

    @Test
    fun `action name is stored as the spec name`() {
        atRequest("/api/admin/user/access")

        service.record(SecurityAction.UNLOCK_USER, "Unlock user maxmustermann@acme.com")

        val event = onlyEvent()
        assertEquals("UNLOCK_USER", event.action)
        assertEquals("Unlock user maxmustermann@acme.com", event.target)
    }
}
