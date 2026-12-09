package org.example.account.controller

import jakarta.validation.Valid
import org.example.account.dto.ChangePasswordRequest
import org.example.account.dto.PasswordChangeResponse
import org.example.account.dto.SignupRequest
import org.example.account.dto.UserResponse
import org.example.account.service.PasswordChangeService
import org.example.account.service.UserService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val userService: UserService,
    private val passwordChangeService: PasswordChangeService,
) {

    @PostMapping("/signup")
    fun signup(@Valid @RequestBody request: SignupRequest): UserResponse =
        userService.register(request)

    @PostMapping("/changepass")
    fun changePassword(
        @Valid @RequestBody request: ChangePasswordRequest,
        @AuthenticationPrincipal principal: UserDetails,
    ): PasswordChangeResponse =
        passwordChangeService.change(login = principal.username, newPassword = request.newPassword!!)
}
