package org.octopusden.octopus.components.registry.server.entity

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ComponentOriginTest {
    @Test
    @DisplayName("SYS-112: a profile origin carries its id and no version")
    fun `SYS-112 profile origin has no version`() {
        val origin = ComponentOrigin.profile("regular-external")

        assertEquals(ComponentOriginType.PROFILE, origin.type)
        assertEquals("regular-external", origin.id)
        assertNull(origin.version)
    }

    @Test
    @DisplayName("SYS-112: a template origin carries its id and version")
    fun `SYS-112 template origin has id and version`() {
        val origin = ComponentOrigin.template("client-plugin", 3)

        assertEquals(ComponentOriginType.COMPONENT_TEMPLATE, origin.type)
        assertEquals("client-plugin", origin.id)
        assertEquals(3, origin.version)
    }

    @Test
    @DisplayName("SYS-112: an origin with a blank id cannot be built")
    fun `SYS-112 blank origin id is rejected`() {
        assertThrows<IllegalArgumentException> { ComponentOrigin.profile(" ") }
        assertThrows<IllegalArgumentException> { ComponentOrigin.template("", 1) }
    }
}
