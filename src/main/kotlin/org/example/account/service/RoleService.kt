package org.example.account.service

import org.example.account.dto.RoleOperation
import org.example.account.dto.UserResponse
import org.example.account.exception.BadRequestException
import org.example.account.exception.NotFoundException
import org.example.account.repository.RoleRepository
import org.example.account.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RoleService(
    private val users: UserRepository,
    private val roles: RoleRepository,
    private val events: SecurityEventService,
) {

    /**
     * Grants or removes one role. [roleName] is bare (`USER`, `ACCOUNTANT`, `ADMINISTRATOR`).
     * Checks run in this order: user, role, administrator grant, administrator remove,
     * role not held, last role, mixed administrative and business roles.
     */
    @Transactional
    fun change(email: String, roleName: String, operation: RoleOperation): UserResponse {
        val user = users.findByEmail(email) ?: throw NotFoundException("User not found!")
        val target = ROLE_PREFIX + roleName
        val roleId = roles.idByName(target) ?: throw NotFoundException("Role not found!")
        val held = roles.roleNamesOf(user.id)

        when (operation) {
            RoleOperation.GRANT -> {
                if (target == ADMINISTRATOR) throw BadRequestException("Can't grant ADMINISTRATOR role!")
                if (target in BUSINESS && ADMINISTRATOR in held) throw mixed()

                if (target !in held) {
                    roles.grant(user.id, roleId)
                    events.record(SecurityAction.GRANT_ROLE, "Grant role $roleName to ${user.email}")
                }
            }
            RoleOperation.REMOVE -> {
                if (target == ADMINISTRATOR) throw BadRequestException("Can't remove ADMINISTRATOR role!")
                if (target !in held) throw BadRequestException("The user does not have a role!")
                if (held.size == 1) throw BadRequestException("The user must have at least one role!")
                roles.revoke(user.id, roleId)
                events.record(SecurityAction.REMOVE_ROLE, "Remove role $roleName from ${user.email}")
            }
        }

        return UserResponse(
            id = user.id,
            name = user.name,
            lastname = user.lastname,
            email = user.email,
            roles = roles.roleNamesOf(user.id),
        )
    }

    private fun mixed() = BadRequestException("The user cannot combine administrative and business roles!")

    private companion object {
        const val ROLE_PREFIX = "ROLE_"
        const val ADMINISTRATOR = "ROLE_ADMINISTRATOR"
        val BUSINESS = setOf("ROLE_USER", "ROLE_ACCOUNTANT", "ROLE_AUDITOR")
    }
}
