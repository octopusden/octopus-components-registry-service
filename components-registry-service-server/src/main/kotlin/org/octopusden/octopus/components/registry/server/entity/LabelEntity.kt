package org.octopusden.octopus.components.registry.server.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.BatchSize
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "labels")
@BatchSize(size = BATCH_FETCH_SIZE)
class LabelEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,
    @Column(name = "value", length = 100, nullable = false, unique = true)
    var value: String = "",
    @Column(name = "description", columnDefinition = "TEXT")
    var description: String? = null,
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    var createdAt: Instant? = null,
    @UpdateTimestamp
    @Column(name = "updated_at")
    var updatedAt: Instant? = null,
)
