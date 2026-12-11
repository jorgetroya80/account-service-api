package org.example.account.config

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.MediaType
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.web.access.AccessDeniedHandler
import tools.jackson.databind.json.JsonMapper
import java.time.Instant

class RestAccessDeniedHandler : AccessDeniedHandler {

    private val json = JsonMapper.builder().build()

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException,
    ) {
        val body = linkedMapOf(
            "timestamp" to Instant.now().toString(),
            "status" to HttpServletResponse.SC_FORBIDDEN,
            "error" to "Forbidden",
            "message" to "Access Denied!",
            "path" to request.requestURI,
        )
        response.status = HttpServletResponse.SC_FORBIDDEN
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.writer.write(json.writeValueAsString(body))
    }
}
