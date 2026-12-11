package org.example.account.exception

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class ApiExceptionHandler {

    data class ErrorBody(
        val timestamp: String,
        val status: Int,
        val error: String,
        val message: String,
        val path: String,
    )

    @ExceptionHandler(ApiException::class)
    fun handleApi(e: ApiException, request: HttpServletRequest): ResponseEntity<ErrorBody> =
        error(e.status, e.error, e.message ?: "", request)

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableBody(request: HttpServletRequest): ResponseEntity<ErrorBody> =
        error(HttpStatus.BAD_REQUEST, HttpStatus.BAD_REQUEST.reasonPhrase, "Malformed request body!", request)

    private fun error(
        status: HttpStatus,
        reason: String,
        message: String,
        request: HttpServletRequest,
    ): ResponseEntity<ErrorBody> =
        ResponseEntity.status(status).body(
            ErrorBody(
                timestamp = Instant.now().toString(),
                status = status.value(),
                error = reason,
                message = message,
                path = request.requestURI,
            ),
        )
}
