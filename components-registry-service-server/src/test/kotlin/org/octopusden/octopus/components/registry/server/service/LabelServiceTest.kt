package org.octopusden.octopus.components.registry.server.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.octopusden.octopus.components.registry.core.exceptions.NotFoundException
import org.octopusden.octopus.components.registry.server.audit.AuditAction
import org.octopusden.octopus.components.registry.server.audit.AuditCorrelationIdProvider
import org.octopusden.octopus.components.registry.server.audit.AuditEntityType
import org.octopusden.octopus.components.registry.server.audit.AuditEvent
import org.octopusden.octopus.components.registry.server.audit.AuditPublisher
import org.octopusden.octopus.components.registry.server.dto.v4.LabelCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.LabelUpdateRequest
import org.octopusden.octopus.components.registry.server.entity.LabelEntity
import org.octopusden.octopus.components.registry.server.repository.ComponentLabelRepository
import org.octopusden.octopus.components.registry.server.repository.LabelRepository
import org.octopusden.octopus.components.registry.server.security.CurrentUserResolver
import org.octopusden.octopus.components.registry.server.service.impl.LabelServiceImpl
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.util.Optional
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.mockito.Mockito.`when` as whenMock

@Timeout(10, unit = TimeUnit.SECONDS)
class LabelServiceTest {
    private val id: UUID = UUID.randomUUID()

    private lateinit var labelRepository: LabelRepository
    private lateinit var componentLabelRepository: ComponentLabelRepository
    private lateinit var applicationEventPublisher: ApplicationEventPublisher
    private lateinit var service: LabelService

    @BeforeEach
    fun setUp() {
        labelRepository = mock(LabelRepository::class.java)
        componentLabelRepository = mock(ComponentLabelRepository::class.java)
        applicationEventPublisher = mock(ApplicationEventPublisher::class.java)
        val auditPublisher =
            AuditPublisher(
                applicationEventPublisher,
                mock(CurrentUserResolver::class.java),
                AuditCorrelationIdProvider(),
                ObjectMapper(),
            )
        service =
            LabelServiceImpl(
                labelRepository,
                componentLabelRepository,
                auditPublisher,
            )

        whenMock(labelRepository.saveAndFlush(any(LabelEntity::class.java))).thenAnswer {
            it.getArgument<LabelEntity>(0).also { e -> if (e.id == null) e.id = UUID.randomUUID() }
        }
    }

    @Test
    @DisplayName("SYS-124: create trims value and normalises description")
    fun `SYS-124 create trims value and normalises description`() {
        whenMock(labelRepository.findByValue("foo")).thenReturn(null)

        val response = service.create(LabelCreateRequest(value = "  foo  ", description = "  baz  "))

        assertEquals("foo", response.value)
        assertEquals("baz", response.description)

        val captor = ArgumentCaptor.forClass(AuditEvent::class.java)
        verify(applicationEventPublisher).publishEvent(captor.capture())
        val event = captor.value
        assertEquals(AuditAction.CREATE, event.action)
        assertEquals(AuditEntityType.LABEL, event.entityType)
        assertEquals(response.id.toString(), event.entityId)
        assertEquals("foo", event.newValue?.get("value"))
        assertNull(event.oldValue)
    }

    @Test
    @DisplayName("SYS-124: create with a duplicate value throws 409")
    fun `SYS-124 create duplicate value is 409`() {
        whenMock(labelRepository.findByValue("foo")).thenReturn(LabelEntity(id = id, value = "foo"))

        val e = assertThrows(ResponseStatusException::class.java) { service.create(LabelCreateRequest(value = "foo")) }
        assertEquals(HttpStatus.CONFLICT, e.statusCode)
    }

    @Test
    @DisplayName("SYS-124: update sets value and description")
    fun `SYS-124 update sets value and description`() {
        whenMock(labelRepository.findById(id)).thenReturn(Optional.of(LabelEntity(id = id, value = "foo", description = "desc")))
        whenMock(labelRepository.findByValue("bar")).thenReturn(null)

        val response = service.update(id, LabelUpdateRequest(value = "bar", description = "new-desc"))

        assertEquals("bar", response.value)
        assertEquals("new-desc", response.description)
    }

    @Test
    @DisplayName("SYS-124: update with null fields leaves them unchanged")
    fun `SYS-124 update null fields are no-op`() {
        whenMock(labelRepository.findById(id)).thenReturn(Optional.of(LabelEntity(id = id, value = "foo", description = "desc")))

        val response = service.update(id, LabelUpdateRequest(value = null, description = null))

        assertEquals("foo", response.value)
        assertEquals("desc", response.description)
    }

    @Test
    @DisplayName("SYS-124: update to an already-used value throws 409")
    fun `SYS-124 update duplicate value is 409`() {
        whenMock(labelRepository.findById(id)).thenReturn(Optional.of(LabelEntity(id = id, value = "foo")))
        whenMock(labelRepository.findByValue("bar")).thenReturn(LabelEntity(id = UUID.randomUUID(), value = "bar"))

        val e = assertThrows(ResponseStatusException::class.java) {
            service.update(id, LabelUpdateRequest(value = "bar"))
        }
        assertEquals(HttpStatus.CONFLICT, e.statusCode)
    }

    @Test
    @DisplayName("SYS-124: update of an unknown id throws 404")
    fun `SYS-124 update unknown id is 404`() {
        whenMock(labelRepository.findById(id)).thenReturn(Optional.empty())

        assertThrows(NotFoundException::class.java) { service.update(id, LabelUpdateRequest(value = "x")) }
    }

    @Test
    @DisplayName("SYS-124: delete of an unknown id throws 404")
    fun `SYS-124 delete unknown id is 404`() {
        whenMock(labelRepository.findById(id)).thenReturn(Optional.empty())

        assertThrows(NotFoundException::class.java) { service.delete(id) }
    }

    @Test
    @DisplayName("SYS-124: delete of an in-use label throws 409")
    fun `SYS-124 delete in-use label is 409`() {
        whenMock(labelRepository.findById(id)).thenReturn(Optional.of(LabelEntity(id = id, value = "foo")))
        whenMock(componentLabelRepository.existsByLabelId(id)).thenReturn(true)

        val e = assertThrows(ResponseStatusException::class.java) { service.delete(id) }
        assertEquals(HttpStatus.CONFLICT, e.statusCode)
        verify(labelRepository, never()).delete(any(LabelEntity::class.java))
    }

    @Test
    @DisplayName("SYS-124: delete of an unused label deletes it and publishes DELETE")
    fun `SYS-124 delete unused label publishes DELETE`() {
        val entity = LabelEntity(id = id, value = "foo", description = "desc")
        whenMock(labelRepository.findById(id)).thenReturn(Optional.of(entity))
        whenMock(componentLabelRepository.existsByLabelId(id)).thenReturn(false)

        service.delete(id)

        verify(labelRepository).delete(entity)
        val captor = ArgumentCaptor.forClass(AuditEvent::class.java)
        verify(applicationEventPublisher).publishEvent(captor.capture())
        val event = captor.value
        assertEquals(AuditAction.DELETE, event.action)
        assertEquals(id.toString(), event.entityId)
        assertEquals("foo", event.oldValue?.get("value"))
        assertNull(event.newValue)
    }
}
