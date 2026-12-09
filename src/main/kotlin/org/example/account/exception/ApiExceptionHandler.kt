package org.example.account.exception

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

/**
 * Builds the contract error body for every [BadRequestException].
 * Boot omits `message` for `@ResponseStatus` errors, so the body is built here.
 */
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
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ErrorBody(
                timestamp = Instant.now().toString(),
                status = HttpStatus.BAD_REQUEST.value(),
                error = HttpStatus.BAD_REQUEST.reasonPhrase,
                message = e.message ?: "",
                path = request.requestURI,
            ),
        )
}
