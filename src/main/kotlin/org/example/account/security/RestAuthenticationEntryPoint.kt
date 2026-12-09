package org.example.account.security

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.MediaType
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import tools.jackson.databind.json.JsonMapper
import java.time.Instant

/**
 * Answers every failed authentication with 401 and an empty message.
 * Writes the body directly: Boot drops an empty `sendError` message,
 * and the contract requires `"message": ""`.
 */
class RestAuthenticationEntryPoint : AuthenticationEntryPoint {

    private val json = JsonMapper.builder().build()

    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException,
    ) {
        val body = linkedMapOf(
            "timestamp" to Instant.now().toString(),
            "status" to HttpServletResponse.SC_UNAUTHORIZED,
            "error" to "Unauthorized",
            "message" to "",
            "path" to request.requestURI,
        )
        response.status = HttpServletResponse.SC_UNAUTHORIZED
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.writer.write(json.writeValueAsString(body))
    }
}
