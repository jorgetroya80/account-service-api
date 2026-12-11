package org.example.account.service

import org.example.account.dto.SignupRequest
import org.example.account.dto.UserResponse
import org.example.account.exception.UserExistException
import org.example.account.repository.RoleRepository
import org.example.account.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

@Service
class UserService(
    private val users: UserRepository,
    private val roles: RoleRepository,
    private val passwordEncoder: PasswordEncoder,
    private val passwordPolicy: PasswordPolicy,
    private val events: SecurityEventService,
    transactionManager: PlatformTransactionManager,
) {

    private val transactions = TransactionTemplate(transactionManager)
    private val registrationLock = Any()

    fun register(request: SignupRequest): UserResponse {
        val name = request.name!!
        val lastname = request.lastname!!
        val email = request.email!!
        val password = request.password!!

        passwordPolicy.check(password)
        val passwordHash = passwordEncoder.encode(password)!!

        return synchronized(registrationLock) {
            transactions.execute {
                if (users.findByEmail(email) != null) throw UserExistException()

                val firstUser = users.count() == 0L
                val id = users.insert(name, lastname, email, passwordHash)
                roles.grant(id, roleId(if (firstUser) ADMINISTRATOR else USER))
                events.record(SecurityAction.CREATE_USER, email.lowercase())

                UserResponse(id, name, lastname, email, roles.roleNamesOf(id))
            }
        }
    }

    private fun roleId(name: String): Long =
        roles.idByName(name) ?: error("role $name is not seeded")

    private companion object {
        const val ADMINISTRATOR = "ROLE_ADMINISTRATOR"
        const val USER = "ROLE_USER"
    }
}
