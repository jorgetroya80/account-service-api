package org.example.account.service

import org.example.account.dto.PasswordChangeResponse
import org.example.account.exception.BadRequestException
import org.example.account.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PasswordChangeService(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val passwordPolicy: PasswordPolicy,
    private val events: SecurityEventService,
) {

    /**
     * [login] comes from the authenticated principal, never from the request.
     * Salted hashes cannot be compared directly, so [PasswordEncoder.matches] decides sameness.
     */
    @Transactional
    fun change(login: String, newPassword: String): PasswordChangeResponse {
        val stored = users.findByEmail(login)
            ?: throw IllegalStateException("authenticated user missing from store: $login")

        passwordPolicy.check(newPassword)
        if (passwordEncoder.matches(newPassword, stored.passwordHash)) {
            throw BadRequestException("The passwords must be different!")
        }

        users.updatePassword(stored.id, passwordEncoder.encode(newPassword)!!)
        events.record(SecurityAction.CHANGE_PASSWORD, stored.email)
        return PasswordChangeResponse(
            email = stored.email,
            status = "The password has been updated successfully",
        )
    }
}
