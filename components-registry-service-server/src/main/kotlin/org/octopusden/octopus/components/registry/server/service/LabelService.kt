package org.octopusden.octopus.components.registry.server.service

import org.octopusden.octopus.components.registry.server.dto.v4.LabelCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.LabelResponse
import org.octopusden.octopus.components.registry.server.dto.v4.LabelUpdateRequest
import java.util.UUID

interface LabelService {
    fun findAll(): List<LabelResponse>

    fun create(request: LabelCreateRequest): LabelResponse

    fun update(
        id: UUID,
        request: LabelUpdateRequest,
    ): LabelResponse

    fun delete(id: UUID)
}
