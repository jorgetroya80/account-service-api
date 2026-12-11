package org.example.account.exception

import org.springframework.http.HttpStatus

open class BadRequestException(message: String) :
    ApiException(HttpStatus.BAD_REQUEST, HttpStatus.BAD_REQUEST.reasonPhrase, message)
