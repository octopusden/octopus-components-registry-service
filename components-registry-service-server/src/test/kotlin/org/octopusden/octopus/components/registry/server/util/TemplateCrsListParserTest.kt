package org.octopusden.octopus.components.registry.server.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.model.ProfileLoad
import org.octopusden.octopus.components.registry.server.model.TemplateParameter
import org.octopusden.octopus.components.registry.server.support.EXAMPLE_DEFAULTS
import org.octopusden.octopus.components.registry.server.support.TEMPLATE_ID
import org.octopusden.octopus.components.registry.server.support.at
import org.octopusden.octopus.components.registry.server.support.designExampleProperties
import org.octopusden.octopus.components.registry.server.support.exampleTemplate
import org.octopusden.octopus.components.registry.server.support.flatten

/** The `options` and `max-selection` keys of a `crs-list` template parameter. */
class TemplateCrsListParserTest {
    private fun load(template: Map<String, Any>): ProfileLoad =
        ComponentProfileParser.parse(designExampleProperties() + flatten(template, TEMPLATE_ID), EXAMPLE_DEFAULTS)

    private fun problems(template: Map<String, Any>): List<String> = load(template).entries.single { it.id == TEMPLATE_ID }.problems

    private fun assertProblem(
        expectedKey: String,
        template: Map<String, Any>,
    ) {
        val problems = problems(template)
        assertTrue(problems.any { it.startsWith("$TEMPLATE_ID.$expectedKey:") }, "expected a problem on '$expectedKey', got $problems")
    }

    private fun withParameter(
        name: String,
        vararg keys: Pair<String, Any>,
    ) = exampleTemplate().apply {
        at("parameters")[name] = linkedMapOf<String, Any>("label" to "Label of $name", "type" to "crs-list").apply { putAll(keys) }
        at("fields.baseConfiguration.build")["buildTasks"] = "build {{ $name }}"
    }

    private fun parameter(
        template: Map<String, Any>,
        name: String,
    ) = load(template)
        .templates
        .single()
        .parameters
        .single { it.name == name } as TemplateParameter.CrsList

    private fun withLabelsParameter(vararg keys: Pair<String, Any>) =
        withParameter("SOLUTION", "list" to "labels", *keys).apply {
            at("fields.baseConfiguration.build").remove("buildTasks")
            at("fields")["labels"] = "{{ SOLUTION }}"
        }

    @Test
    @DisplayName("a labels crs-list takes options and max-selection")
    fun crsListOptionsAndMaxSelection() {
        val template = withLabelsParameter("options" to listOf("helm", "ansible"), "max-selection" to "1")

        assertEquals(emptyList<String>(), problems(template))
        val parameter = parameter(template, "SOLUTION")
        assertEquals(listOf("helm", "ansible"), parameter.options)
        assertEquals(1, parameter.maxSelection)
    }

    @Test
    @DisplayName("a crs-list without options or max-selection has neither")
    fun crsListWithoutOptions() {
        val parameter = parameter(withLabelsParameter(), "SOLUTION")

        assertEquals(null, parameter.options)
        assertEquals(null, parameter.maxSelection)
    }

    @Test
    @DisplayName("labels options are not checked on load: any label loads")
    fun labelsOptionsNotCheckedOnLoad() {
        assertEquals(emptyList<String>(), problems(withLabelsParameter("options" to listOf("no-such-label"))))
    }

    @Test
    @DisplayName("an option outside a static list is a problem naming options")
    fun optionNotInStaticList() {
        assertProblem(
            "parameters.BS.options",
            withParameter("BS", "list" to "build-systems", "options" to listOf("GRADLE", "NO_SUCH")),
        )
    }

    @Test
    @DisplayName("max-selection on a single-value list is a problem")
    fun maxSelectionOnSingleValueList() {
        assertProblem(
            "parameters.BS.max-selection",
            withParameter("BS", "list" to "build-systems", "max-selection" to "1"),
        )
    }

    @Test
    @DisplayName("an empty options list is a problem")
    fun crsListEmptyOptions() {
        assertProblem("parameters.SOLUTION.options", withLabelsParameter("options" to ""))
    }

    @Test
    @DisplayName("a repeated crs-list option is a problem")
    fun crsListRepeatedOption() {
        assertProblem("parameters.SOLUTION.options", withLabelsParameter("options" to listOf("helm", "helm")))
    }

    @Test
    @DisplayName("a crs-list default outside the options is a problem")
    fun crsListDefaultNotAnOption() {
        assertProblem("parameters.SOLUTION.default", withLabelsParameter("options" to listOf("helm", "ansible"), "default" to "other"))
    }

    @Test
    @DisplayName("a crs-list default over max-selection is a problem")
    fun crsListDefaultOverMaxSelection() {
        assertProblem(
            "parameters.SOLUTION.default",
            withLabelsParameter("options" to listOf("helm", "ansible"), "max-selection" to "1", "default" to listOf("helm", "ansible")),
        )
    }
}
