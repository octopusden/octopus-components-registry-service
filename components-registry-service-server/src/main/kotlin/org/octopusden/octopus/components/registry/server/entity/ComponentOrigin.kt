package org.octopusden.octopus.components.registry.server.entity

import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated

/** What a component was created from. */
enum class ComponentOriginType {
    PROFILE,
    COMPONENT_TEMPLATE,
}

/**
 * The profile or component template a component was created from, recorded at the create and
 * never changed. Built only through [profile] and [template], so a stored value always has a
 * non-blank id, and a version exactly when it is a template.
 */
@Embeddable
class ComponentOrigin private constructor(
    @Enumerated(EnumType.STRING)
    @Column(name = "origin_type", length = 32)
    val type: ComponentOriginType,
    @Column(name = "origin_id", columnDefinition = "TEXT")
    val id: String,
    @Column(name = "origin_version")
    val version: Int?,
) {
    override fun equals(other: Any?): Boolean = other is ComponentOrigin && type == other.type && id == other.id && version == other.version

    override fun hashCode(): Int = listOf(type, id, version).hashCode()

    override fun toString(): String = "ComponentOrigin(type=$type, id=$id, version=$version)"

    companion object {
        fun profile(id: String): ComponentOrigin = ComponentOrigin(ComponentOriginType.PROFILE, requireId(id), null)

        fun template(
            id: String,
            version: Int,
        ): ComponentOrigin = ComponentOrigin(ComponentOriginType.COMPONENT_TEMPLATE, requireId(id), version)

        private fun requireId(id: String): String {
            require(id.isNotBlank()) { "origin id must not be blank" }
            return id
        }
    }
}
