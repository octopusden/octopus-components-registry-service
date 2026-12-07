package org.octopusden.octopus.components.registry.server.dto.v4

import io.swagger.v3.oas.annotations.media.Schema
import org.octopusden.octopus.components.registry.server.entity.ComponentOrigin
import org.octopusden.octopus.components.registry.server.entity.ComponentOriginType

/** The profile or component template a component was created from. */
data class ComponentOriginResponse(
    val type: Type,
    @field:Schema(description = "The profile id or the component template id.")
    val id: String,
    @field:Schema(description = "The template version the component was created from; null for a profile.", nullable = true)
    val version: Int?,
) {
    enum class Type {
        PROFILE,
        COMPONENT_TEMPLATE,
    }

    companion object {
        fun from(origin: ComponentOrigin) =
            ComponentOriginResponse(
                type =
                    when (origin.type) {
                        ComponentOriginType.PROFILE -> Type.PROFILE
                        ComponentOriginType.COMPONENT_TEMPLATE -> Type.COMPONENT_TEMPLATE
                    },
                id = origin.id,
                version = origin.version,
            )
    }
}
