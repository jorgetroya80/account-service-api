package org.example.account.service

import org.example.account.exception.BadRequestException
import org.example.account.exception.NotFoundException
import org.example.account.repository.RoleRepository
import org.example.account.repository.StoredUser
import org.example.account.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AccessService(
    private val users: UserRepository,
    private val roles: RoleRepository,
    private val events: SecurityEventService,
) {

    /**
     * Locks the user. Administrators cannot be locked. Locking an already locked user changes
     * nothing and records no event. Returns the stored email.
     */
    @Transactional
    fun lock(email: String): String {
        val user = find(email)
        if (isAdministrator(user)) throw BadRequestException("Can't lock the ADMINISTRATOR!")
        if (!user.locked) {
            users.setLocked(user.id, true)
            events.record(SecurityAction.LOCK_USER, "Lock user ${user.email}")
        }
        return user.email
    }

    /**
     * Unlocks the user and clears the failure counter. Unlocking an unlocked non-administrator
     * changes nothing and records no event. The administrator always records UNLOCK_USER.
     */
    @Transactional
    fun unlock(email: String): String {
        val user = find(email)
        if (user.locked) {
            users.setLocked(user.id, false)
            users.resetFailedAttempts(user.id)
            events.record(SecurityAction.UNLOCK_USER, "Unlock user ${user.email}")
        } else if (isAdministrator(user)) {
            events.record(SecurityAction.UNLOCK_USER, "Unlock user ${user.email}")
        }
        return user.email
    }

    private fun find(email: String?): StoredUser {
        if (email.isNullOrBlank()) throw BadRequestException("The user must not be empty!")
        return users.findByEmail(email) ?: throw NotFoundException("User not found!")
    }

    private fun isAdministrator(user: StoredUser): Boolean =
        roles.roleNamesOf(user.id).contains(ADMINISTRATOR)

    private companion object {
        const val ADMINISTRATOR = "ROLE_ADMINISTRATOR"
    }
}
