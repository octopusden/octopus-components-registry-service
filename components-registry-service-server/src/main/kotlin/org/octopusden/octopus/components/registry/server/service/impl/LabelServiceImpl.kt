package org.octopusden.octopus.components.registry.server.service.impl

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.octopusden.octopus.components.registry.core.exceptions.NotFoundException
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.dto.v4.LabelCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.LabelResponse
import org.octopusden.octopus.components.registry.server.dto.v4.LabelUpdateRequest
import org.octopusden.octopus.components.registry.server.entity.LabelEntity
import org.octopusden.octopus.components.registry.server.event.AuditEvent
import org.octopusden.octopus.components.registry.server.mapper.toLabelAuditValue
import org.octopusden.octopus.components.registry.server.mapper.toLabelResponse
import org.octopusden.octopus.components.registry.server.repository.ComponentLabelRepository
import org.octopusden.octopus.components.registry.server.repository.LabelRepository
import org.octopusden.octopus.components.registry.server.security.CurrentUserResolver
import org.octopusden.octopus.components.registry.server.service.LabelService
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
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
    private val applicationEventPublisher: ApplicationEventPublisher,
    private val currentUserResolver: CurrentUserResolver,
    private val objectMapper: ObjectMapper,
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
        publishAudit("CREATE", saved.id!!, emptyMap(), saved.toAuditValue())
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
        val oldValue = entity.toAuditValue()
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
        publishAudit("UPDATE", id, oldValue, saved.toAuditValue())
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
        publishAudit("DELETE", id, entity.toAuditValue(), emptyMap())
        log.info("Label deleted: id=$id, value='${entity.value}'")
    }

    private fun publishAudit(
        action: String,
        entityId: UUID,
        oldValue: Map<String, Any?>?,
        newValue: Map<String, Any?>?,
    ) {
        applicationEventPublisher.publishEvent(
            AuditEvent(
                entityType = ENTITY_TYPE,
                entityId = entityId.toString(),
                action = action,
                changedBy = currentUserResolver.currentUsername(),
                oldValue = oldValue,
                newValue = newValue,
            ),
        )
    }

    private fun LabelEntity.toAuditValue(): Map<String, Any?> =
        objectMapper.convertValue(toLabelAuditValue(), object : TypeReference<Map<String, Any?>>() {})

    private companion object {
        private const val ENTITY_TYPE = "Label"
        private val log = LoggerFactory.getLogger(LabelServiceImpl::class.java)
    }
}
