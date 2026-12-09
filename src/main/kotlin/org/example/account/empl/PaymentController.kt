package org.example.account.empl

import org.example.account.auth.UserRepository
import org.example.account.auth.UserResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/empl")
class PaymentController(private val users: UserRepository) {

    /** Identity comes from the authenticated principal, never from the request. */
    @GetMapping("/payment")
    fun payment(@AuthenticationPrincipal principal: UserDetails): UserResponse {
        val stored = users.findByEmail(principal.username)
            ?: throw UsernameNotFoundException("User not found")
        return UserResponse(
            id = stored.id,
            name = stored.name,
            lastname = stored.lastname,
            email = stored.email,
        )
    }
}
