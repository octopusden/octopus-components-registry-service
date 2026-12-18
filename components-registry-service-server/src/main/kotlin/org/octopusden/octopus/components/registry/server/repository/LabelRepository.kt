package org.octopusden.octopus.components.registry.server.repository

import org.octopusden.octopus.components.registry.server.entity.LabelEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface LabelRepository : JpaRepository<LabelEntity, UUID> {
    fun findByValue(value: String): LabelEntity?

    /** All label values, sorted ascending; backs `/meta/labels/dictionary` and the template list values. */
    @Query(
        "SELECT l.value FROM LabelEntity l " +
            "WHERE l.value IS NOT NULL AND TRIM(l.value) <> '' " +
            "ORDER BY l.value",
    )
    fun findAllValuesSorted(): List<String>
}
