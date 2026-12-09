package org.example.account.service

import org.example.account.exception.BadRequestException
import org.springframework.stereotype.Component

/** Rules applied to every new password: signup and changepass. */
@Component
class PasswordPolicy(private val breached: BreachedPasswords) {

    fun check(password: String) {
        if (password.length < MIN_LENGTH) {
            throw BadRequestException("Password length must be $MIN_LENGTH chars minimum!")
        }
        if (breached.isBreached(password)) {
            throw BadRequestException("The password is in the hacker's database!")
        }
    }

    companion object {
        const val MIN_LENGTH = 12
    }
}
