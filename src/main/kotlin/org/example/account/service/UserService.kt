package org.example.account.service

import org.example.account.dto.SignupRequest
import org.example.account.dto.UserResponse
import org.example.account.exception.UserExistException
import org.example.account.repository.UserRepository
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

@Service
class UserService(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val passwordPolicy: PasswordPolicy,
) {

    fun register(request: SignupRequest): UserResponse {
        val name = request.name!!
        val lastname = request.lastname!!
        val email = request.email!!
        val password = request.password!!

        passwordPolicy.check(password)
        if (users.findByEmail(email) != null) throw UserExistException()

        val id = users.insert(
            name = name,
            lastname = lastname,
            email = email,
            passwordHash = passwordEncoder.encode(password)!!,
        )
        return UserResponse(id = id, name = name, lastname = lastname, email = email)
    }

    /** [login] comes from the authenticated principal. */
    fun profile(login: String): UserResponse {
        val stored = users.findByEmail(login)
            ?: throw UsernameNotFoundException("User not found")
        return UserResponse(
            id = stored.id,
            name = stored.name,
            lastname = stored.lastname,
            email = stored.email,
        )
    }
}
