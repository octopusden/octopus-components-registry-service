package org.octopusden.octopus.components.registry.server.audit

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.octopusden.octopus.components.registry.server.dto.v4.LabelAuditValue
import org.octopusden.octopus.components.registry.server.security.CurrentUserResolver
import org.springframework.context.ApplicationEventPublisher
import java.util.concurrent.TimeUnit

@Timeout(10, unit = TimeUnit.SECONDS)
class AuditPublisherTest {
    private lateinit var applicationEventPublisher: ApplicationEventPublisher
    private lateinit var currentUserResolver: CurrentUserResolver
    private lateinit var publisher: AuditPublisher

    @BeforeEach
    fun setUp() {
        applicationEventPublisher = mock(ApplicationEventPublisher::class.java)
        currentUserResolver = mock(CurrentUserResolver::class.java)
        publisher = AuditPublisher(applicationEventPublisher, currentUserResolver, AuditCorrelationIdProvider(), ObjectMapper())
    }

    @Test
    @DisplayName("publishes with resolved changedBy, trimmed metadata and a correlation id")
    fun `publisher resolves changedBy and normalizes metadata`() {
        `when`(currentUserResolver.currentUsername()).thenReturn("alice")

        publisher.publish(
            entityType = AuditEntityType.COMPONENT,
            entityId = "c1",
            action = AuditAction.UPDATE,
            oldValue = mapOf("a" to 1),
            newValue = mapOf("a" to 2),
            jiraTaskKey = "  KEY-1  ",
            changeComment = "  note  ",
        )

        val event = capturedEvent()
        assertEquals(AuditEntityType.COMPONENT, event.entityType)
        assertEquals("c1", event.entityId)
        assertEquals(AuditAction.UPDATE, event.action)
        assertEquals("alice", event.changedBy)
        assertEquals("KEY-1", event.jiraTaskKey)
        assertEquals("note", event.changeComment)
        assertEquals(mapOf("a" to 1), event.oldValue)
        assertEquals(mapOf("a" to 2), event.newValue)
        assertNotNull(event.correlationId)
    }

    @Test
    @DisplayName("blank change metadata is normalized to null")
    fun `blank metadata normalizes to null`() {
        publisher.publish(
            entityType = AuditEntityType.LABEL,
            entityId = "l1",
            action = AuditAction.CREATE,
            newValue = mapOf("value" to "x"),
            jiraTaskKey = "   ",
            changeComment = "",
        )

        val event = capturedEvent()
        assertNull(event.jiraTaskKey)
        assertNull(event.changeComment)
    }

    @Test
    @DisplayName("an explicit changedBy wins over the resolved username")
    fun `changedBy override wins over resolved username`() {
        `when`(currentUserResolver.currentUsername()).thenReturn("alice")

        publisher.publish(
            entityType = AuditEntityType.COMPONENT,
            entityId = "c1",
            action = AuditAction.UPDATE,
            oldValue = mapOf("autoRelease" to false),
            newValue = mapOf("autoRelease" to true),
            changedBy = "system",
        )

        assertEquals("system", capturedEvent().changedBy)
    }

    @Test
    @DisplayName("a typed snapshot DTO is serialized to a map before publishing")
    fun `typed snapshot DTO is serialized`() {
        publisher.publish(
            entityType = AuditEntityType.LABEL,
            entityId = "l1",
            action = AuditAction.CREATE,
            newValue = LabelAuditValue(value = "foo", description = "bar"),
        )

        assertEquals(mapOf("value" to "foo", "description" to "bar"), capturedEvent().newValue)
    }

    private fun capturedEvent(): AuditEvent {
        val captor = ArgumentCaptor.forClass(AuditEvent::class.java)
        verify(applicationEventPublisher).publishEvent(captor.capture())
        return captor.value
    }
}
