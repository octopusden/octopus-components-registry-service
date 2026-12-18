package org.octopusden.octopus.components.registry.server.controller

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.support.PostgresV4TestBase
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

/**
 * SYS-098-EXPR: expression support on the v4 generic-artifact write path.
 *
 * Verifies that:
 *  - all six allowed placeholders (`${'$'}{version}`, `${'$'}{major}`, `${'$'}{minor}`,
 *    `${'$'}{service}`, `${'$'}{fix}`, `${'$'}{build}`) are accepted.
 *  - a disallowed placeholder (e.g. `${'$'}{unknownProp}`) is rejected with 400.
 *  - a SpEL static-method call (e.g. `${'$'}{T(java.lang.String).valueOf(123)}`) is rejected with 400.
 *  - a plain literal path is still accepted (regression guard).
 *  - a comma in a single path item is rejected with 400.
 *  - a dot-only segment is rejected with 400.
 */
class GenericArtifactExpressionV4Test : PostgresV4TestBase() {
    // -------------------------------------------------------------------------
    // SYS-098-EXPR-001: ${version} template accepted, stored verbatim
    // -------------------------------------------------------------------------

    @Test
    @DisplayName(
        "SYS-098-EXPR-001: POST component with genericArtifact path containing \${version} " +
            "→ 2xx; template preserved verbatim on GET",
    )
    fun `SYS-098-EXPR-001 version template accepted and stored verbatim`() {
        val templatePath = "releases/expr-test/\${version}/expr-test.tar.gz"
        val createBody = componentBody("ga-expr-001", templatePath)

        val createResult = mvc.perform(
            post("/rest/api/4/components")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody),
        )
        val createResponse = createResult
            .andExpect(status().is2xxSuccessful)
            .andReturn()
            .response
            .contentAsString

        val id = objectMapper.readTree(createResponse)["id"].asText()

        val getResult = mvc.perform(get("/rest/api/4/components/$id").with(adminJwt()))
        val getBody = getResult
            .andExpect(status().isOk)
            .andReturn()
            .response
            .contentAsString

        val tree = objectMapper.readTree(getBody)
        val baseConfig = tree
            .path("configurations")
            .firstOrNull { it.path("rowType").asText() == "BASE" }
            ?: error("Component must have a BASE row; response=$getBody")

        val artifacts = baseConfig.path("genericArtifacts")
        assertEquals(1, artifacts.size(), "Expected 1 genericArtifact; got: $artifacts")
        assertEquals(templatePath, artifacts[0].path("path").asText(), "Template must be stored verbatim")
    }

    // -------------------------------------------------------------------------
    // SYS-098-EXPR-002: invalid SpEL expression → 400
    // -------------------------------------------------------------------------

    @Test
    @DisplayName(
        "SYS-098-EXPR-002: POST component with genericArtifact path containing disallowed " +
            "placeholder \${unknownProp} → 400",
    )
    fun `SYS-098-EXPR-002 disallowed placeholder rejected with 400`() {
        val result = mvc.perform(
            post("/rest/api/4/components")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(componentBody("ga-expr-002", "releases/bad/\${unknownProp}/file")),
        )
        result.andExpect(status().isBadRequest)
    }

    // -------------------------------------------------------------------------
    // SYS-098-EXPR-003: plain literal path still accepted (regression)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName(
        "SYS-098-EXPR-003: POST component with plain literal genericArtifact path → 2xx",
    )
    fun `SYS-098-EXPR-003 plain literal path accepted`() {
        val result = mvc.perform(
            post("/rest/api/4/components")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(componentBody("ga-expr-003", "releases/demo-tool/1.0.0/demo-tool.tar.gz")),
        )
        result.andExpect(status().is2xxSuccessful)
    }

    // -------------------------------------------------------------------------
    // SYS-098-EXPR-004: comma in a single path item → 400
    // -------------------------------------------------------------------------

    @Test
    @DisplayName(
        "SYS-098-EXPR-004: POST component with comma in a single genericArtifact path → 400",
    )
    fun `SYS-098-EXPR-004 comma in single path rejected with 400`() {
        val result = mvc.perform(
            post("/rest/api/4/components")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(componentBody("ga-expr-004", "releases/1.0/a.tar.gz,releases/1.0/b.tar.gz")),
        )
        result.andExpect(status().isBadRequest)
    }

    // -------------------------------------------------------------------------
    // SYS-098-EXPR-005: dot-only segment → 400
    // -------------------------------------------------------------------------

    @Test
    @DisplayName(
        "SYS-098-EXPR-005: POST component with dot-only segment in genericArtifact path → 400",
    )
    fun `SYS-098-EXPR-005 dot-only segment rejected with 400`() {
        val result = mvc.perform(
            post("/rest/api/4/components")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(componentBody("ga-expr-005", "releases/../../../etc/passwd")),
        )
        result.andExpect(status().isBadRequest)
    }

    // -------------------------------------------------------------------------
    // SYS-098-EXPR-006: SpEL static-method call → 400 (allowlist distinguishes fixed vs vulnerable)
    // Without the fix the validator evaluates T(java.lang.String).valueOf(123) → "123" and returns 2xx.
    // -------------------------------------------------------------------------

    @Test
    @DisplayName(
        "SYS-098-EXPR-006: POST component with SpEL static method call in genericArtifact path → 400 " +
            "(allowlist blocks T(java.lang.String).valueOf(123); without the fix the validator evaluates it to \"123\" and returns 2xx)",
    )
    fun `SYS-098-EXPR-006 SpEL static method call rejected with 400`() {
        val result = mvc.perform(
            post("/rest/api/4/components")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    componentBody(
                        "ga-expr-006",
                        "a/b/\${T(java.lang.String).valueOf(123)}",
                    ),
                ),
        )
        result.andExpect(status().isBadRequest)
    }

    // -------------------------------------------------------------------------
    // SYS-098-EXPR-007: all six allowed placeholders accepted
    // -------------------------------------------------------------------------

    @Test
    @DisplayName(
        "SYS-098-EXPR-007: POST component with all six allowed placeholders " +
            "(\${version}, \${major}, \${minor}, \${service}, \${fix}, \${build}) → 2xx",
    )
    fun `SYS-098-EXPR-007 all six allowed placeholders accepted`() {
        val result = mvc.perform(
            post("/rest/api/4/components")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    componentBody(
                        "ga-expr-007",
                        "releases/\${major}/\${minor}/\${service}/\${fix}/\${build}/\${version}/file.tar.gz",
                    ),
                ),
        )
        result.andExpect(status().is2xxSuccessful)
    }

    // -------------------------------------------------------------------------

    private fun componentBody(
        nameSuffix: String,
        genericPath: String,
    ) = """
        {
          "name": "generic-expr-$nameSuffix",
          "componentOwner": "owner1",
          "group": {"groupKey": "org.example.test", "isFake": false},
          "baseConfiguration": {
            "build": {"buildSystem": "MAVEN"},
            "genericArtifacts": [{"path": "$genericPath"}]
          }
        }
        """.trimIndent()
}
