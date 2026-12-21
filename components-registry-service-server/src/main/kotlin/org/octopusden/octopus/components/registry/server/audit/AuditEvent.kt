package org.octopusden.octopus.components.registry.server.audit

data class AuditEvent(
    val entityType: AuditEntityType,
    val entityId: String,
    val action: AuditAction,
    val changedBy: String? = null,
    val oldValue: Map<String, Any?>? = null,
    val newValue: Map<String, Any?>? = null,
    val jiraTaskKey: String? = null,
    val changeComment: String? = null,
    val correlationId: String? = null,
)
