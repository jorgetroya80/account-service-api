package org.example.account.controller

import org.example.account.dto.UserResponse
import org.example.account.service.UserService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/empl")
class PaymentController(private val userService: UserService) {

    /** Identity comes from the authenticated principal, never from the request. */
    @GetMapping("/payment")
    fun payment(@AuthenticationPrincipal principal: UserDetails): UserResponse =
        userService.profile(principal.username)
}
