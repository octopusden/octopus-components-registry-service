package org.octopusden.octopus.components.registry.server.dto.v4

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class LabelResponse(
    val id: UUID,
    val value: String,
    val description: String?,
    val createdAt: Instant?,
    val updatedAt: Instant?,
)

data class LabelCreateRequest(
    @field:NotBlank(message = "must not be blank")
    @field:Size(max = 100, message = "must be at most 100 characters")
    val value: String,
    val description: String? = null,
)

data class LabelUpdateRequest(
    @field:Pattern(regexp = ".*\\S.*", message = "must not be blank")
    @field:Size(max = 100, message = "must be at most 100 characters")
    val value: String? = null,
    val description: String? = null,
)

data class LabelAuditValue(
    val value: String,
    val description: String?,
)
