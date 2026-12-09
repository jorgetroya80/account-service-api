package org.example.account.service

import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component

/** Breached-password set loaded once from `breached-passwords.txt` on the classpath. */
@Component
class BreachedPasswords {

    private val entries: Set<String> =
        ClassPathResource(RESOURCE).inputStream.bufferedReader().useLines { lines ->
            lines.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        }

    /** Case-insensitive exact match. */
    fun isBreached(password: String): Boolean = password.lowercase() in entries

    private companion object {
        const val RESOURCE = "breached-passwords.txt"
    }
}
