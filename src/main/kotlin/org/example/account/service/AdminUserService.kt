package org.example.account.service

import org.example.account.exception.BadRequestException
import org.example.account.exception.NotFoundException
import org.example.account.dto.UserResponse
import org.example.account.repository.PayrollRepository
import org.example.account.repository.RoleRepository
import org.example.account.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AdminUserService(
    private val users: UserRepository,
    private val roles: RoleRepository,
    private val payrolls: PayrollRepository,
    private val events: SecurityEventService,
) {

    @Transactional
    fun delete(email: String): String {
        val user = users.findByEmail(email) ?: throw NotFoundException("User not found!")
        if (roles.roleNamesOf(user.id).contains(ADMINISTRATOR)) {
            throw BadRequestException("Can't remove ADMINISTRATOR role!")
        }
        payrolls.deleteAllForUser(user.id)
        users.delete(user.id)
        events.record(SecurityAction.DELETE_USER, user.email)
        return user.email
    }

    fun list(): List<UserResponse> =
        users.findAll().map { user ->
            UserResponse(
                id = user.id,
                name = user.name,
                lastname = user.lastname,
                email = user.email,
                roles = roles.roleNamesOf(user.id),
            )
        }

    private companion object {
        const val ADMINISTRATOR = "ROLE_ADMINISTRATOR"
    }
}
