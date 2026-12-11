package org.example.account.service

import org.example.account.repository.SecurityEventRepository
import org.example.account.repository.StoredSecurityEvent
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import java.time.Instant

@Service
class SecurityEventService(private val events: SecurityEventRepository) {

    fun record(action: SecurityAction, target: String, subject: String? = null, path: String? = null) {
        events.insert(
            date = Instant.now(),
            action = action.name,
            subject = subject ?: currentSubject(),
            target = target,
            path = path ?: currentPath(),
        )
    }

    fun list(): List<StoredSecurityEvent> = events.findAllAscending()

    private fun currentSubject(): String {
        val auth = SecurityContextHolder.getContext().authentication
        return if (auth == null || !auth.isAuthenticated || auth is AnonymousAuthenticationToken) ANONYMOUS else auth.name
    }

    private fun currentPath(): String =
        (RequestContextHolder.getRequestAttributes() as? ServletRequestAttributes)?.request?.requestURI ?: ""

    private companion object {
        const val ANONYMOUS = "Anonymous"
    }
}
