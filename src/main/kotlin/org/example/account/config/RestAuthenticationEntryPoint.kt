package org.example.account.config

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.example.account.service.LoginAttemptService
import org.springframework.http.MediaType
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import tools.jackson.databind.json.JsonMapper
import java.time.Instant
import java.util.Base64

class RestAuthenticationEntryPoint(private val attempts: LoginAttemptService) : AuthenticationEntryPoint {

    private val json = JsonMapper.builder().build()

    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException,
    ) {
        attempts.failed(attemptedLogin(request.getHeader("Authorization")), request.requestURI)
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

    companion object {
        /** Login name from a Basic header, or null when absent or undecodable. */
        fun attemptedLogin(header: String?): String? {
            if (header == null || !header.startsWith("Basic ")) return null
            return try {
                val decoded = String(Base64.getDecoder().decode(header.removePrefix("Basic ")), Charsets.UTF_8)
                val colon = decoded.indexOf(':')
                if (colon <= 0) null else decoded.substring(0, colon)
            } catch (e: IllegalArgumentException) {
                null
            }
        }
    }
}
