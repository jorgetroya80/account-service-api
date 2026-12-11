package org.example.account.exception

import org.springframework.http.HttpStatus

open class ApiException(
    val status: HttpStatus,
    val error: String,
    message: String,
) : RuntimeException(message)
