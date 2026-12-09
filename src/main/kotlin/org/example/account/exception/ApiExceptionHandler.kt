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

    @ExceptionHandler(BadRequestException::class)
    fun handleBadRequest(e: BadRequestException, request: HttpServletRequest): ResponseEntity<ErrorBody> =
        badRequest(e.message ?: "", request)

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableBody(request: HttpServletRequest): ResponseEntity<ErrorBody> =
        badRequest("Malformed request body!", request)

    private fun badRequest(message: String, request: HttpServletRequest): ResponseEntity<ErrorBody> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ErrorBody(
                timestamp = Instant.now().toString(),
                status = HttpStatus.BAD_REQUEST.value(),
                error = HttpStatus.BAD_REQUEST.reasonPhrase,
                message = message,
                path = request.requestURI,
            ),
        )
}
