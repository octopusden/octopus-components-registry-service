package org.octopusden.octopus.components.registry.server.repository

import org.octopusden.octopus.components.registry.server.entity.ComponentLabelEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentLabelId
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface ComponentLabelRepository : JpaRepository<ComponentLabelEntity, ComponentLabelId> {
    fun findByComponentId(componentId: UUID): List<ComponentLabelEntity>

    @Query("SELECT cl.label.value FROM ComponentLabelEntity cl WHERE cl.componentId = :componentId ORDER BY cl.label.value")
    fun findValuesByComponentId(componentId: UUID): List<String>

    // Distinct label values currently attached to at least one component; backs `/meta/labels`.
    @Query(
        "SELECT DISTINCT cl.label.value FROM ComponentLabelEntity cl " +
            "WHERE cl.label.value IS NOT NULL AND TRIM(cl.label.value) <> '' " +
            "ORDER BY cl.label.value",
    )
    fun findDistinctLabelValues(): List<String>

    fun existsByLabelId(labelId: UUID): Boolean
}
