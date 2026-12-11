package org.example.account.dto

data class UserResponse(
    val id: Long,
    val name: String,
    val lastname: String,
    val email: String,
    val roles: List<String>,
)
