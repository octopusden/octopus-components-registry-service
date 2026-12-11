package org.octopusden.octopus.components.registry.server.consistency

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.dto.v4.MarkerChildrenPayload
import org.octopusden.octopus.components.registry.server.mapper.SCALAR_ATTRIBUTE_PATHS

/**
 * SYS-117 — completeness of the classification of writable paths.
 *
 * Reflection walks the v4 write request types and their nested DTOs; every `Type.field` it reaches must be
 * classified in [EditorResolverMatrix]. [SCALAR_ATTRIBUTE_PATHS] must equal the scalar paths classified there.
 * A new field that the classification does not cover fails here, before any reader is checked.
 */
class EditorResolverCompletenessTest {
    @Test
    @DisplayName("SYS-117: every field of a v4 write request type, nested DTOs included, is classified")
    fun `SYS-117 every field of a v4 write request type is classified`() {
        val classified = listOf(NON_CONFIGURATION_FIELDS.keys, EXCLUDED_FIELDS.keys, FIELD_ALIASES.keys, MARKER_CHILD_PATHS.keys)
        val unclassified =
            REACHABLE_WRITE_TYPES
                .filter { type -> ASPECT_REQUEST_TYPES.values.none { it == type } }
                .flatMap(::fieldKeys)
                .filter { key -> classified.none { key in it } }
        assertTrue(unclassified.isEmpty(), "write request fields not classified in the matrix: $unclassified")
    }

    @Test
    @DisplayName("SYS-117: every aspect request field is a classified configuration path")
    fun `SYS-117 every aspect request field is a classified configuration path`() {
        val unclassified =
            ASPECT_REQUEST_TYPES.flatMap { (aspect, type) ->
                fieldKeys(type).map { it.substringAfter('.') }.map { "$aspect.$it" }.filter { it !in CONFIG_PATHS }
            }
        assertTrue(unclassified.isEmpty(), "aspect fields not classified in the matrix: $unclassified")
    }

    @Test
    @DisplayName("SYS-117: SCALAR_ATTRIBUTE_PATHS and the matrix's scalar paths are the same set")
    fun `SYS-117 scalar attribute paths and classified scalar paths are the same set`() {
        assertTrue(
            SCALAR_ATTRIBUTE_PATHS == SCALAR_CONFIG_PATHS,
            "unclassified scalars: ${SCALAR_ATTRIBUTE_PATHS - SCALAR_CONFIG_PATHS}; " +
                "classified scalars that are not written: ${SCALAR_CONFIG_PATHS - SCALAR_ATTRIBUTE_PATHS}",
        )
    }

    @Test
    @DisplayName("SYS-117: marker payload fields map to classified marker paths")
    fun `SYS-117 marker child fields map to classified marker paths`() {
        val payloadFields = fieldKeys(MarkerChildrenPayload::class.java)
        val unmapped = payloadFields.filter { it !in MARKER_CHILD_PATHS }
        assertTrue(unmapped.isEmpty(), "marker payload fields not mapped: $unmapped")
        assertTrue(MARKER_CHILD_PATHS.values.all { it in CONFIG_PATHS }, "marker child paths missing from the matrix")
    }

    @Test
    @DisplayName("SYS-117: every known gap references an existing TD entry")
    fun `SYS-117 every known gap references an existing TD entry`() {
        val tdDir = requireNotNull(techDebtDirectory()) { "docs/registry/tech-debt not found above the test classes" }
        // Vacuous while the known-gaps file lists no entry.
        val missing =
            EditorResolverKnownGaps.entries.filter { gap ->
                tdDir.listFiles().orEmpty().none { it.name.startsWith("${gap.td.lowercase().replace("td-", "")}-") }
            }
        assertTrue(missing.isEmpty(), "known gaps without a TD file: $missing")
    }

    @Test
    @DisplayName("SYS-117: a field is classified once, as configuration, non-configuration, excluded or alias")
    fun `SYS-117 classifications do not overlap`() {
        val maps = listOf(NON_CONFIGURATION_FIELDS, EXCLUDED_FIELDS, FIELD_ALIASES, MARKER_CHILD_PATHS)
        val twice =
            maps
                .flatMap { it.keys }
                .groupingBy { it }
                .eachCount()
                .filterValues { it > 1 }
                .keys
        assertTrue(twice.isEmpty(), "classified in more than one map: $twice")
        assertTrue(FIELD_ALIASES.values.all { it in CONFIG_PATHS }, "alias targets missing from the matrix")
        assertTrue(CONFIG_PATHS.isNotEmpty(), "no configuration paths classified")
    }
}
