package org.example.account.exception

import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ApiExceptionHandlerTest {

    private val handler = ApiExceptionHandler()

    private fun request(uri: String) = MockHttpServletRequest("PUT", uri).apply { requestURI = uri }

    @Test
    fun `not found maps to 404 with error contract body`() {
        val response = handler.handleApi(NotFoundException("User not found!"), request("/api/admin/user/role"))

        assertEquals(404, response.statusCode.value())
        val body = assertNotNull(response.body)
        assertEquals(404, body.status)
        assertEquals("Not Found", body.error)
        assertEquals("User not found!", body.message)
        assertEquals("/api/admin/user/role", body.path)
        assertNotNull(body.timestamp)
    }

    @Test
    fun `bad request keeps 400 and reason phrase`() {
        val response = handler.handleApi(BadRequestException("x"), request("/api/acct/payments"))

        assertEquals(400, response.statusCode.value())
        assertEquals("Bad Request", assertNotNull(response.body).error)
    }

    @Test
    fun `generic api exception carries its own status and error`() {
        val response = handler.handleApi(
            ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Access Denied!"),
            request("/x"),
        )

        assertEquals(403, response.statusCode.value())
        val body = assertNotNull(response.body)
        assertEquals("Forbidden", body.error)
        assertEquals("Access Denied!", body.message)
    }
}
