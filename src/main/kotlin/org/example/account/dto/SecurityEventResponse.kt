package org.example.account.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class SecurityEventResponse(
    val id: Long,
    val date: String,
    val action: String,
    val subject: String,
    @JsonProperty("object") val target: String,
    val path: String,
)
