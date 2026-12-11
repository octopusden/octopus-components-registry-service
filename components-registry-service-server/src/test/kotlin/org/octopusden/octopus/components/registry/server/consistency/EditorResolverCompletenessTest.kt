package org.octopusden.octopus.components.registry.server.consistency

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.dto.v4.MarkerChildrenPayload
import org.octopusden.octopus.components.registry.server.mapper.SCALAR_ATTRIBUTE_PATHS
import java.io.File

/**
 * SYS-117 — completeness of the write→read matrix.
 *
 * Reflection over the v4 write request types, the aspect request types and [SCALAR_ATTRIBUTE_PATHS]
 * must find every writable field classified in [EditorResolverMatrix]. A new field that the matrix
 * does not classify fails here, before any reader is checked.
 */
class EditorResolverCompletenessTest {
    @Test
    @DisplayName("SYS-117: every field of a v4 write request type is classified")
    fun `SYS-117 every field of a v4 write request type is classified`() {
        val unclassified =
            WRITE_REQUEST_TYPES
                .flatMap { type -> writeFieldNames(type).map { "${type.simpleName}.$it" } }
                .filter { entry ->
                    val field = entry.substringAfter('.')
                    field !in NON_CONFIGURATION_FIELDS &&
                        field !in EXCLUDED_FIELDS &&
                        field !in FIELD_ALIASES &&
                        field !in MARKER_CHILD_PATHS &&
                        field !in ASPECT_REQUEST_TYPES
                }
        assertTrue(unclassified.isEmpty(), "write request fields not classified in the matrix: $unclassified")
    }

    @Test
    @DisplayName("SYS-117: every field of an aspect request is a classified configuration path")
    fun `SYS-117 every aspect request field is a classified configuration path`() {
        val unclassified =
            ASPECT_REQUEST_TYPES.flatMap { (aspect, type) ->
                writeFieldNames(type).map { "$aspect.$it" }.filter { it !in CONFIG_PATHS }
            }
        assertTrue(unclassified.isEmpty(), "aspect fields not classified in the matrix: $unclassified")
    }

    @Test
    @DisplayName("SYS-117: SCALAR_ATTRIBUTE_PATHS and the matrix's scalar paths are the same set")
    fun `SYS-117 scalar attribute paths and matrix scalar paths are the same set`() {
        val matrixScalars = CONFIG_PATHS.keys.filter { it in SCALAR_ATTRIBUTE_PATHS }.toSet()
        assertTrue(
            SCALAR_ATTRIBUTE_PATHS == matrixScalars,
            "unclassified scalars: ${SCALAR_ATTRIBUTE_PATHS - matrixScalars}; " +
                "scalars without a matrix row: ${matrixScalars - SCALAR_ATTRIBUTE_PATHS}",
        )
    }

    @Test
    @DisplayName("SYS-117: marker child payload fields map to classified marker paths")
    fun `SYS-117 marker child fields map to classified marker paths`() {
        val payloadFields = writeFieldNames(MarkerChildrenPayload::class.java)
        assertTrue(payloadFields == MARKER_CHILD_PATHS.keys, "marker payload fields ${payloadFields - MARKER_CHILD_PATHS.keys}")
        assertTrue(MARKER_CHILD_PATHS.values.all { it in CONFIG_PATHS }, "marker child paths missing from the matrix")
    }

    @Test
    @DisplayName("SYS-117: every known gap references an existing TD entry")
    fun `SYS-117 every known gap references an existing TD entry`() {
        val tdDir = File("../docs/registry/tech-debt")
        assertTrue(tdDir.isDirectory, "tech-debt directory not found at ${tdDir.absolutePath}")
        val missing =
            EditorResolverKnownGaps.entries.filter { gap ->
                tdDir.listFiles().orEmpty().none { it.name.startsWith("${gap.td.lowercase().replace("td-", "")}-") }
            }
        assertTrue(missing.isEmpty(), "known gaps without a TD file: $missing")
    }

    @Test
    @DisplayName("SYS-117: a field is classified once, as configuration, non-configuration or excluded")
    fun `SYS-117 classifications do not overlap`() {
        val overlap = NON_CONFIGURATION_FIELDS.keys intersect EXCLUDED_FIELDS.keys
        assertTrue(overlap.isEmpty(), "classified as both non-configuration and excluded: $overlap")
        assertTrue(
            (NON_CONFIGURATION_FIELDS.keys intersect FIELD_ALIASES.keys).isEmpty(),
            "a field is both an alias and non-configuration",
        )
        assertTrue(matrixCellCount() > 0, "the matrix has no applicable cells")
    }
}
