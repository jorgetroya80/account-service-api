package org.example.account.auth

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice(assignableTypes = [AuthController::class])
class UserExistHandler {

    data class ErrorBody(
        val timestamp: String,
        val status: Int,
        val error: String,
        val message: String,
        val path: String,
    )

    @ExceptionHandler(UserExistException::class)
    fun handle(e: UserExistException, request: HttpServletRequest): ResponseEntity<ErrorBody> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ErrorBody(
                timestamp = Instant.now().toString(),
                status = HttpStatus.BAD_REQUEST.value(),
                error = "Bad Request",
                message = e.message ?: "User exist!",
                path = request.requestURI,
            ),
        )
}
