package org.example.account.controller

import org.example.account.service.PayrollQueryService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/empl")
class PaymentController(private val payrolls: PayrollQueryService) {

    @GetMapping("/payment")
    fun payment(
        @AuthenticationPrincipal principal: UserDetails,
        @RequestParam(required = false) period: String?,
    ): Any =
        if (period == null) payrolls.history(principal.username)
        else payrolls.forPeriod(principal.username, period)
}
