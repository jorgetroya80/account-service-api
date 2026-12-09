package org.example.account.auth

import jakarta.validation.Valid
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
) {

    @PostMapping("/signup")
    fun signup(@Valid @RequestBody request: SignupRequest): UserResponse {
        val name = request.name!!
        val lastname = request.lastname!!
        val email = request.email!!

        if (users.findByEmail(email) != null) throw UserExistException()

        val id = users.insert(
            name = name,
            lastname = lastname,
            email = email,
            passwordHash = passwordEncoder.encode(request.password!!)!!,
        )
        return UserResponse(id = id, name = name, lastname = lastname, email = email)
    }
}
