package org.example.account.exception

import org.springframework.http.HttpStatus

class NotFoundException(message: String) :
    ApiException(HttpStatus.NOT_FOUND, HttpStatus.NOT_FOUND.reasonPhrase, message)
