package org.octopusden.octopus.components.registry.server.mapper

import org.octopusden.octopus.components.registry.server.dto.v4.LabelAuditValue
import org.octopusden.octopus.components.registry.server.dto.v4.LabelResponse
import org.octopusden.octopus.components.registry.server.entity.LabelEntity

fun LabelEntity.toLabelResponse() =
    LabelResponse(
        id = id!!,
        value = value,
        description = description,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun LabelEntity.toLabelAuditValue() =
    LabelAuditValue(
        value = value,
        description = description,
    )
