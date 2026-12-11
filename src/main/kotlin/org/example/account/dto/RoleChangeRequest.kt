package org.example.account.dto

data class RoleChangeRequest(
    val user: String?,
    val role: String?,
    val operation: RoleOperation,
)

enum class RoleOperation { GRANT, REMOVE }
