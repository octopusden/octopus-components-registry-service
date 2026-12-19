package org.octopusden.octopus.components.registry.server.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.model.ComponentTemplate
import org.octopusden.octopus.components.registry.server.support.EXAMPLE_DEFAULTS
import org.octopusden.octopus.components.registry.server.support.EXAMPLE_VALUES
import org.octopusden.octopus.components.registry.server.support.at
import org.octopusden.octopus.components.registry.server.support.exampleTemplate
import org.octopusden.octopus.components.registry.server.support.parsedTemplate

class TemplateProblemsTest {
    /** A second VCS entry built only from `UI`, which renders empty for a value of separators only. */
    private val uiEntry =
        parsedTemplate(
            exampleTemplate().apply {
                at("parameters")["UI"] = linkedMapOf("label" to "UI", "type" to "text")
                at("fields.baseConfiguration")["vcsEntries"] =
                    listOf(
                        linkedMapOf("vcsPath" to "ssh://git@git.example.com/plugin.git"),
                        linkedMapOf("vcsPath" to "{{ UI | kebab }}", "checkoutDirectory" to "{{ UI | kebab }}"),
                    )
            },
        )

    private val emptyUi = EXAMPLE_VALUES + ("UI" to listOf("---"))

    private fun rendered(
        template: ComponentTemplate = parsedTemplate(),
        overrides: Map<String, List<String>> = emptyMap(),
        values: Map<String, List<String>> = EXAMPLE_VALUES,
    ) = TemplateRenderer.render(template, values, overrides, EXAMPLE_DEFAULTS, jiraTaskKey = null, changeComment = null)

    private fun withRule(
        path: String,
        pattern: String,
    ) = parsedTemplate(
        exampleTemplate().apply { put("rules", linkedMapOf(path to linkedMapOf("pattern" to pattern, "message" to "Broken."))) },
    )

    @Test
    @DisplayName("Decision 7: a rule failing on a field built from parameters names the field and those parameters")
    fun ruleOnParameters() {
        val template = withRule("name", "^[a-z]+-plugin-x.*$")

        val problems = TemplateProblems.rules(template, rendered(template))

        assertEquals(
            listOf(TemplateProblem(listOf("name"), setOf("CLIENT_CODE", "PLUGIN_CODE"), templateProblem = false, "name: Broken.")),
            problems,
        )
    }

    @Test
    @DisplayName("Decision 7: every rule is checked and every failure collected")
    fun everyRule() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    put(
                        "rules",
                        linkedMapOf(
                            "name" to linkedMapOf("pattern" to "x.*", "message" to "m1"),
                            "displayName" to linkedMapOf("pattern" to "x.*", "message" to "m2"),
                            "clientCode" to linkedMapOf("pattern" to "ACME", "message" to "m3"),
                        ),
                    )
                },
            )

        assertEquals(listOf("name", "displayName"), TemplateProblems.rules(template, rendered(template)).flatMap { it.fields })
    }

    @Test
    @DisplayName("Decision 9: a create failure on a field built from parameters names them")
    fun createFailureOnParameters() {
        val problem = TemplateProblems.create(parsedTemplate(), "name: a component with name 'acme-plugin-core' already exists", rendered())

        assertEquals(listOf("name"), problem.fields)
        assertEquals(setOf("CLIENT_CODE", "PLUGIN_CODE"), problem.parameters)
        assertEquals(false, problem.templateProblem)
    }

    @Test
    @DisplayName("Decision 9: a create failure on a fixed field is a template problem")
    fun createFailureOnFixedField() {
        val problem = TemplateProblems.create(parsedTemplate(), "Field 'jira.projectKey' is not editable", rendered())

        assertEquals(listOf("baseConfiguration.jira.projectKey"), problem.fields)
        assertEquals(emptySet<String>(), problem.parameters)
        assertEquals(true, problem.templateProblem)
    }

    @Test
    @DisplayName("Decision 9: a create failure on a field the template leaves unset is a template problem")
    fun createFailureOnUnsetField() {
        val message = "releaseManager is required when distribution is explicit and external"

        val problem = TemplateProblems.create(parsedTemplate(), message, rendered())

        assertEquals(listOf("releaseManager"), problem.fields)
        assertEquals(true, problem.templateProblem)
    }

    @Test
    @DisplayName("Decision 9: of the paths a message concerns, only those the template set are named")
    fun onlySetPaths() {
        val problem = TemplateProblems.create(parsedTemplate(), "artifactIds: invalid artifact 'x y' — literal IDs only", rendered())

        assertEquals(listOf("artifactIds[0].groupPattern", "artifactIds[0].mode", "artifactIds[0].artifactTokens"), problem.fields)
        assertEquals(setOf("CLIENT_CODE", "PLUGIN_CODE"), problem.parameters)
    }

    @Test
    @DisplayName("an invalid override is reported on the overridden field, not as a template problem")
    fun overrideProblem() {
        val problem =
            TemplateProblems.create(
                parsedTemplate(),
                "Field 'jira.projectKey' is not editable",
                rendered(overrides = mapOf("baseConfiguration.jira.projectKey" to listOf("OTHER"))),
            )

        assertEquals(listOf("baseConfiguration.jira.projectKey"), problem.fields)
        assertEquals(false, problem.templateProblem)
    }

    @Test
    @DisplayName("Decision 9: a message attributed to no field is reported without one")
    fun unattributed() {
        assertEquals(
            TemplateProblem(emptyList(), emptySet(), templateProblem = false, "Invalid version range: '[1,'"),
            TemplateProblems.create(parsedTemplate(), "Invalid version range: '[1,'", rendered()),
        )
    }

    @Test
    @DisplayName("SYS-110: a VCS entry whose vcsPath rendered empty is a problem naming the field and its parameters")
    fun `SYS-110 empty vcs path is a problem`() {
        val path = "baseConfiguration.vcsEntries[1].vcsPath"

        val problem = TemplateProblem(listOf(path), setOf("UI"), templateProblem = false, "$path: required, and it rendered empty")

        assertEquals(listOf(problem), TemplateProblems.blankVcsPaths(uiEntry, rendered(uiEntry, values = emptyUi)))
        val givenUi = EXAMPLE_VALUES + ("UI" to listOf("Web UI"))
        assertEquals(emptyList<TemplateProblem>(), TemplateProblems.blankVcsPaths(uiEntry, rendered(uiEntry, values = givenUi)))
    }

    @Test
    @DisplayName("SYS-110: a create failure on a field that rendered empty names the parameters it is built from")
    fun `SYS-110 failure on an empty field names its parameters`() {
        val problem =
            TemplateProblems.create(
                uiEntry,
                "vcsEntries[1].checkoutDirectory: required: VCS root 1 (plugin) is already checked out at the checkout root, " +
                    "and only one VCS root can be.",
                rendered(uiEntry, values = emptyUi),
            )

        assertEquals(listOf("baseConfiguration.vcsEntries[1].checkoutDirectory"), problem.fields)
        assertEquals(setOf("UI"), problem.parameters)
        assertEquals(false, problem.templateProblem)
    }

    @Test
    @DisplayName("SYS-122: a Source Path failure names the sourcePath and its parameters; without one, a repeat names the vcsPath")
    fun `SYS-122 source path failure names its parameters`() {
        val sourcePath = "baseConfiguration.vcsEntries[1].sourcePath"
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["UI"] = linkedMapOf("label" to "UI", "type" to "text")
                    at("fields.baseConfiguration")["vcsEntries"] =
                        listOf(
                            linkedMapOf("vcsPath" to "ssh://git@git.example.com/plugin.git"),
                            linkedMapOf(
                                "vcsPath" to "ssh://git@git.example.com/plugin.git",
                                "checkoutDirectory" to "ui",
                                "sourcePath" to "{{ UI }}",
                            ),
                        )
                },
            )
        val values = EXAMPLE_VALUES + ("UI" to listOf("../x"))

        val repeatedWording = "VCS root 1 (plugin) already checks out the same repository and Source Path"
        val format =
            TemplateProblems.create(
                template,
                "vcsEntries[1].sourcePath: '../x' is not a valid Source Path: use a relative path",
                rendered(template, values = values),
            )
        val repeated =
            TemplateProblems.create(
                template,
                "vcsEntries[1].sourcePath: $repeatedWording ('../x'). Change it",
                rendered(template, values = values),
            )
        val unset =
            TemplateProblems.create(
                uiEntry,
                "vcsEntries[1].sourcePath: $repeatedWording (the whole repository).",
                rendered(uiEntry, values = EXAMPLE_VALUES + ("UI" to listOf("plugin"))),
            )

        assertEquals(listOf(sourcePath), format.fields)
        assertEquals(setOf("UI"), format.parameters)
        assertEquals(listOf(sourcePath, "baseConfiguration.vcsEntries[1].vcsPath"), repeated.fields)
        assertEquals(listOf("baseConfiguration.vcsEntries[1].vcsPath"), unset.fields)
    }

    @Test
    @DisplayName("Decision 4: a fixed label not in the labels dictionary is a template problem on labels")
    fun fixedLabel() {
        assertEquals(emptyList<TemplateProblem>(), TemplateProblems.fixedLabels(parsedTemplate(), setOf("plugin", "ui")))

        val problems = TemplateProblems.fixedLabels(parsedTemplate(), setOf("ui"))

        assertEquals(listOf(listOf("labels")), problems.map { it.fields })
        assertEquals(true, problems.single().templateProblem)
    }

    @Test
    @DisplayName("a blank fixed label is dropped on render, so it loads, renders without it and is not checked against the dictionary")
    fun blankFixedLabel() {
        val template = parsedTemplate(exampleTemplate().apply { at("fields")["labels"] = listOf("plugin", "") })

        assertEquals(listOf("plugin"), rendered(template).request.labels.toList())
        assertEquals(emptyList<TemplateProblem>(), TemplateProblems.fixedLabels(template, setOf("plugin")))
    }
}
