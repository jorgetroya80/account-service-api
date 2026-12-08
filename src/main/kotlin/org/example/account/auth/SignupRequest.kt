package org.example.account.auth

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class SignupRequest(
    @field:NotBlank
    val name: String?,

    @field:NotBlank
    val lastname: String?,

    @field:NotBlank
    @field:Pattern(
        regexp = CORPORATE_EMAIL_REGEX,
        flags = [Pattern.Flag.CASE_INSENSITIVE],
        message = "must be a corporate email ending with @acme.com",
    )
    val email: String?,

    @field:NotBlank
    val password: String?,
) {
    companion object {
        const val CORPORATE_EMAIL_REGEX = "^[^@\\s]+@acme\\.com$"
    }
}
