package org.example.account.dto

import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.constraints.NotBlank

data class ChangePasswordRequest(
    @field:NotBlank
    @field:JsonProperty("new_password")
    val newPassword: String?,
)
