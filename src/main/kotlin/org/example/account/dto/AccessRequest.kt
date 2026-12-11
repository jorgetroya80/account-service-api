package org.example.account.dto

data class AccessRequest(
    val user: String?,
    val operation: AccessOperation,
)

enum class AccessOperation { LOCK, UNLOCK }
