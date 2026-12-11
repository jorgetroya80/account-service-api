package org.example.account.service

import org.example.account.repository.RoleRepository
import org.example.account.repository.UserRepository
import org.springframework.context.event.EventListener
import org.springframework.security.authentication.event.AuthenticationSuccessEvent
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class LoginAttemptService(
    private val users: UserRepository,
    private val roles: RoleRepository,
    private val events: SecurityEventService,
) {

    @Transactional
    fun failed(login: String?, path: String) {
        if (login == null) return
        events.record(SecurityAction.LOGIN_FAILED, path, subject = login, path = path)

        val user = users.findByEmail(login) ?: return
        if (user.locked) return

        if (users.incrementFailedAttempts(user.id) != THRESHOLD) return
        events.record(SecurityAction.BRUTE_FORCE, path, subject = user.email, path = path)
        if (roles.roleNamesOf(user.id).contains(ADMINISTRATOR)) return

        users.setLocked(user.id, true)
        events.record(SecurityAction.LOCK_USER, "Lock user ${user.email}", subject = user.email, path = path)
    }

    /** Clears the counter after a successful authentication. */
    @Transactional
    fun succeeded(login: String) {
        users.findByEmail(login)?.let { users.resetFailedAttempts(it.id) }
    }

    @EventListener
    fun onAuthenticationSuccess(event: AuthenticationSuccessEvent) {
        succeeded(event.authentication.name)
    }

    companion object {
        const val THRESHOLD = 5
        private const val ANONYMOUS = "Anonymous"
        private const val ADMINISTRATOR = "ROLE_ADMINISTRATOR"
    }
}
