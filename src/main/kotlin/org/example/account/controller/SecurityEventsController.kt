package org.example.account.controller

import org.example.account.dto.SecurityEventResponse
import org.example.account.service.SecurityEventService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class SecurityEventsController(private val events: SecurityEventService) {

    @GetMapping("/api/security/events", "/api/security/events/")
    fun list(): List<SecurityEventResponse> =
        events.list().map {
            SecurityEventResponse(it.id, it.date.toString(), it.action, it.subject, it.target, it.path)
        }
}
