package org.octopusden.octopus.components.registry.server.audit

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.security.CurrentUserResolver
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@ConditionalOnDatabaseEnabled
@Component
class AuditPublisher(
    private val applicationEventPublisher: ApplicationEventPublisher,
    private val currentUserResolver: CurrentUserResolver,
    private val auditCorrelationIdProvider: AuditCorrelationIdProvider,
    private val objectMapper: ObjectMapper,
) {
    fun publish(
        entityType: AuditEntityType,
        entityId: String,
        action: AuditAction,
        oldValue: Any? = null,
        newValue: Any? = null,
        jiraTaskKey: String? = null,
        changeComment: String? = null,
        changedBy: String? = null,
    ) {
        applicationEventPublisher.publishEvent(
            AuditEvent(
                entityType = entityType,
                entityId = entityId,
                action = action,
                changedBy = changedBy ?: currentUserResolver.currentUsername(),
                oldValue = snapshot(oldValue),
                newValue = snapshot(newValue),
                jiraTaskKey = jiraTaskKey?.trim()?.ifBlank { null },
                changeComment = changeComment?.trim()?.ifBlank { null },
                correlationId = auditCorrelationIdProvider.current(),
            ),
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun snapshot(value: Any?): Map<String, Any?>? =
        when (value) {
            null -> null
            is Map<*, *> -> value as Map<String, Any?>
            else -> objectMapper.convertValue(value, object : TypeReference<Map<String, Any?>>() {})
        }
}
