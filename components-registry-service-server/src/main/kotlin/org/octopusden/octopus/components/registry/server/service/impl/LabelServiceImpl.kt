package org.octopusden.octopus.components.registry.server.service.impl

import org.octopusden.octopus.components.registry.core.exceptions.NotFoundException
import org.octopusden.octopus.components.registry.server.audit.AuditAction
import org.octopusden.octopus.components.registry.server.audit.AuditEntityType
import org.octopusden.octopus.components.registry.server.audit.AuditPublisher
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.dto.v4.LabelCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.LabelResponse
import org.octopusden.octopus.components.registry.server.dto.v4.LabelUpdateRequest
import org.octopusden.octopus.components.registry.server.entity.LabelEntity
import org.octopusden.octopus.components.registry.server.mapper.toLabelAuditValue
import org.octopusden.octopus.components.registry.server.mapper.toLabelResponse
import org.octopusden.octopus.components.registry.server.repository.ComponentLabelRepository
import org.octopusden.octopus.components.registry.server.repository.LabelRepository
import org.octopusden.octopus.components.registry.server.service.LabelService
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@ConditionalOnDatabaseEnabled
@Service
class LabelServiceImpl(
    private val labelRepository: LabelRepository,
    private val componentLabelRepository: ComponentLabelRepository,
    private val auditPublisher: AuditPublisher,
) : LabelService {
    override fun findAll(): List<LabelResponse> =
        labelRepository
            .findAll(Sort.by("value"))
            .map(LabelEntity::toLabelResponse)

    @Transactional
    override fun create(request: LabelCreateRequest): LabelResponse {
        val value = request.value.trim()
        if (labelRepository.findByValue(value) != null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Label already exists: '$value'")
        }
        val saved =
            labelRepository.saveAndFlush(
                LabelEntity(
                    value = value,
                    description = request.description?.trim()?.ifEmpty { null },
                ),
            )
        auditPublisher.publish(
            entityType = AuditEntityType.LABEL,
            entityId = saved.id!!.toString(),
            action = AuditAction.CREATE,
            newValue = saved.toLabelAuditValue(),
        )
        log.info("Label created: id=${saved.id}, value='${saved.value}'")
        return saved.toLabelResponse()
    }

    @Transactional
    override fun update(
        id: UUID,
        request: LabelUpdateRequest,
    ): LabelResponse {
        val entity = labelRepository
            .findById(id)
            .orElseThrow { NotFoundException("Label not found: '$id'") }
        val oldValue = entity.toLabelAuditValue()
        request.value?.trim()?.let { value ->
            if (value != entity.value) {
                if (labelRepository.findByValue(value) != null) {
                    throw ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Label already exists: '$value'",
                    )
                }
                entity.value = value
            }
        }
        request.description?.let {
            entity.description = it.trim().ifEmpty { null }
        }
        val saved = labelRepository.saveAndFlush(entity)
        auditPublisher.publish(
            entityType = AuditEntityType.LABEL,
            entityId = id.toString(),
            action = AuditAction.UPDATE,
            oldValue = oldValue,
            newValue = saved.toLabelAuditValue(),
        )
        log.info("Label updated: id=$id, value='${saved.value}'")
        return saved.toLabelResponse()
    }

    @Transactional
    override fun delete(id: UUID) {
        val entity = labelRepository.findById(id).orElseThrow {
            NotFoundException("Label not found: '$id'")
        }
        if (componentLabelRepository.existsByLabelId(id)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Label is in use by at least one component: '${entity.value}'",
            )
        }
        labelRepository.delete(entity)
        auditPublisher.publish(
            entityType = AuditEntityType.LABEL,
            entityId = id.toString(),
            action = AuditAction.DELETE,
            oldValue = entity.toLabelAuditValue(),
        )
        log.info("Label deleted: id=$id, value='${entity.value}'")
    }

    private companion object {
        private val log = LoggerFactory.getLogger(LabelServiceImpl::class.java)
    }
}
