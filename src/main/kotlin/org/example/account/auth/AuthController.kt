package org.example.account.auth

import jakarta.validation.Valid
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController {

    @PostMapping("/signup")
    fun signup(@Valid @RequestBody request: SignupRequest): UserResponse =
        UserResponse(
            name = request.name!!,
            lastname = request.lastname!!,
            email = request.email!!,
        )
}
