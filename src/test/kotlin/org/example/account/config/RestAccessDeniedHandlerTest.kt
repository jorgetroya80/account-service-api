package org.example.account.config

import org.example.account.service.SecurityAction
import org.example.account.service.SecurityEventService
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.access.AccessDeniedException
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import tools.jackson.databind.json.JsonMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RestAccessDeniedHandlerTest {

    private val json = JsonMapper.builder().build()
    private val events = mock(SecurityEventService::class.java)

    private fun handle(uri: String): MockHttpServletResponse {
        val request = MockHttpServletRequest("GET", uri).apply { requestURI = uri }
        val response = MockHttpServletResponse()
        RestAccessDeniedHandler(events).handle(request, response, AccessDeniedException("denied"))
        return response
    }

    @Test
    fun `records ACCESS_DENIED with the request path as target and path`() {
        handle("/api/admin/user")

        verify(events).record(SecurityAction.ACCESS_DENIED, "/api/admin/user", path = "/api/admin/user")
    }

    @Test
    fun `responds 403 with JSON content type`() {
        val response = handle("/api/admin/user")
        assertEquals(403, response.status)
        assertTrue(response.contentType!!.startsWith("application/json"))
    }

    @Test
    fun `body has exact contract keys`() {
        val body = json.readTree(handle("/api/admin/user").contentAsString)
        assertEquals(
            setOf("timestamp", "status", "error", "message", "path"),
            body.propertyNames().toList().toSet(),
        )
    }

    @Test
    fun `body carries Access Denied message and request URI`() {
        val body = json.readTree(handle("/api/admin/user/role").contentAsString)
        assertEquals(403, body.get("status").asInt())
        assertEquals("Forbidden", body.get("error").asString())
        assertEquals("Access Denied!", body.get("message").asString())
        assertEquals("/api/admin/user/role", body.get("path").asString())
    }

    @Test
    fun `body has no stack trace or exception detail`() {
        val raw = handle("/api/admin/user").contentAsString
        assertFalse(raw.contains("denied"))
        assertFalse(raw.contains("Exception"))
        assertFalse(raw.contains("password", ignoreCase = true))
    }
}
