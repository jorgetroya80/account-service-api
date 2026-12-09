package org.example.account.controller

import org.example.account.dto.PaymentRequest
import org.example.account.dto.StatusResponse
import org.example.account.service.PayrollService
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/acct")
class PayrollController(private val payrollService: PayrollService) {

    @PostMapping("/payments")
    fun upload(@RequestBody payments: List<PaymentRequest>): StatusResponse {
        payrollService.upload(payments)
        return StatusResponse("Added successfully!")
    }

    @PutMapping("/payments")
    fun correct(@RequestBody payment: PaymentRequest): StatusResponse {
        payrollService.correct(payment)
        return StatusResponse("Updated successfully!")
    }
}
