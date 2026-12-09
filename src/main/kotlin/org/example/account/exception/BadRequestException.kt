package org.example.account.exception

/** Client error answered with 400 and the given message. */
open class BadRequestException(message: String) : RuntimeException(message)
