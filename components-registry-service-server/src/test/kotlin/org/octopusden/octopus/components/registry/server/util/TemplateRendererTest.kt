package org.octopusden.octopus.components.registry.server.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.octopusden.octopus.components.registry.server.dto.v4.ArtifactIdRequest
import org.octopusden.octopus.components.registry.server.dto.v4.MavenArtifactRequest
import org.octopusden.octopus.components.registry.server.dto.v4.VcsEntryRequest
import org.octopusden.octopus.components.registry.server.model.ComponentTemplate
import org.octopusden.octopus.components.registry.server.support.EXAMPLE_DEFAULTS
import org.octopusden.octopus.components.registry.server.support.EXAMPLE_VALUES
import org.octopusden.octopus.components.registry.server.support.at
import org.octopusden.octopus.components.registry.server.support.exampleTemplate
import org.octopusden.octopus.components.registry.server.support.parsedTemplate
import org.octopusden.octopus.components.registry.server.util.ComponentProfileParser

class TemplateRendererTest {
    private fun render(
        template: ComponentTemplate = parsedTemplate(),
        values: Map<String, List<String>> = EXAMPLE_VALUES,
        overrides: Map<String, List<String>> = emptyMap(),
        defaults: Map<String, String> = EXAMPLE_DEFAULTS,
    ) = TemplateRenderer.render(template, values, overrides, defaults, jiraTaskKey = "PLUGINS-12", changeComment = "Onboarding ACME")

    @Test
    @DisplayName("Decision 6: the design example renders to the expected request")
    fun designExampleRequest() {
        val request = render().request

        assertEquals("acme-plugin-core", request.name)
        assertEquals("CORE API for ACME", request.displayName)
        assertEquals("jdoe", request.componentOwner)
        assertEquals("ACME", request.clientCode)
        assertEquals(setOf("plugin"), request.labels)
        assertEquals(
            listOf(ArtifactIdRequest(groupPattern = "org.example.plugins.acme", mode = "EXPLICIT", artifactTokens = listOf("core"))),
            request.artifactIds,
        )
        val base = requireNotNull(request.baseConfiguration)
        assertEquals("GRADLE", base.build?.buildSystem)
        assertEquals("build", base.build?.buildTasks)
        assertEquals(
            listOf(
                VcsEntryRequest(vcsPath = "ssh://git@git.example.com/clients/acme/plugin.git", branch = "main", tag = "\$module-\$version"),
            ),
            base.vcsEntries,
        )
        assertEquals("PLUGINS", base.jira?.projectKey)
        assertEquals("acme-plugin-core", base.jira?.versionPrefix)
        assertEquals("\$versionPrefix-\$baseVersionFormat", base.jira?.versionFormat)
        assertEquals("UNSUPPORTED", base.escrow?.generation)
    }

    @Test
    @DisplayName("Decision 6: sources name the parameters each set field came from; fixed and defaulted fields have none")
    fun designExampleSources() {
        val sources = render().sources

        assertEquals(setOf("CLIENT_CODE", "PLUGIN_CODE"), sources["name"])
        assertEquals(setOf("PLUGIN_NAME", "CLIENT_CODE"), sources["displayName"])
        assertEquals(setOf("COMPONENT_OWNER"), sources["componentOwner"])
        assertEquals(emptySet<String>(), sources["labels"])
        assertEquals(emptySet<String>(), sources["baseConfiguration.jira.projectKey"])
        assertEquals(emptySet<String>(), sources["baseConfiguration.vcsEntries[0].branch"])
    }

    @Test
    @DisplayName("R1: expressions are replaced, converted by lower, upper, title or kebab, and the text around them kept")
    fun r1FreeText() {
        assertEquals("acme-plugin-core", render(values = EXAMPLE_VALUES + ("CLIENT_CODE" to listOf("Acme"))).request.name)
    }

    @Test
    @DisplayName("R1: title and kebab render through a field, same as lower and upper")
    fun r1TitleAndKebabFilters() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("fields")["displayName"] = "{{ PLUGIN_NAME | title }}-{{ CLIENT_CODE | kebab }}"
                },
            )

        val rendered =
            render(
                template,
                EXAMPLE_VALUES + ("PLUGIN_NAME" to listOf("payment-methods")) + ("CLIENT_CODE" to listOf("Payment Methods")),
            )

        assertEquals("Payment Methods-payment-methods", rendered.request.displayName)
    }

    @Test
    @DisplayName("R2: a free-text field that kebab collapses to empty is unset, as any other empty render is")
    fun r2KebabCollapseToEmpty() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("fields")["displayName"] = "{{ PLUGIN_NAME | kebab }}"
                },
            )

        val rendered = render(template, EXAMPLE_VALUES + ("PLUGIN_NAME" to listOf("---")))

        assertNull(rendered.request.displayName)
        assertFalse("displayName" in rendered.sources)
    }

    @Test
    @DisplayName("R2: a free-text field that title collapses to empty is unset, as any other empty render is")
    fun r2TitleCollapseToEmpty() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("fields")["displayName"] = "{{ PLUGIN_NAME | title }}"
                },
            )

        val rendered = render(template, EXAMPLE_VALUES + ("PLUGIN_NAME" to listOf("- -")))

        assertNull(rendered.request.displayName)
        assertFalse("displayName" in rendered.sources)
    }

    @Test
    @DisplayName("R2: an empty optional parameter is replaced by nothing; a free-text field that ends up empty is unset")
    fun r2EmptyValues() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["SUFFIX"] = linkedMapOf("label" to "Suffix", "type" to "text", "required" to "false")
                    at("fields")["name"] = "{{ CLIENT_CODE | lower }}-plugin{{ SUFFIX }}"
                    at("fields.baseConfiguration.build")["buildTasks"] = "{{ SUFFIX }}"
                },
            )

        val rendered = render(template, EXAMPLE_VALUES + ("SUFFIX" to emptyList()))

        assertEquals("acme-plugin", rendered.request.name)
        assertNull(
            rendered.request.baseConfiguration
                ?.build
                ?.buildTasks,
        )
        assertFalse("baseConfiguration.build.buildTasks" in rendered.sources)
    }

    @Test
    @DisplayName("R3: a CRS value or person field set to {{ NAME }} takes the value as it is")
    fun r3WholeValues() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["BS"] = linkedMapOf("label" to "Build system", "type" to "crs-list", "list" to "build-systems")
                    at("fields.baseConfiguration.build")["buildSystem"] = "{{ BS }}"
                },
            )

        val rendered = render(template, EXAMPLE_VALUES + ("BS" to listOf("MAVEN")))

        assertEquals(
            "MAVEN",
            rendered.request.baseConfiguration
                ?.build
                ?.buildSystem,
        )
        assertEquals(setOf("BS"), rendered.sources["baseConfiguration.build.buildSystem"])
    }

    @Test
    @DisplayName("R4: a free-text list renders each item; an empty item is dropped; a multi-value parameter becomes one item per value")
    fun r4FreeTextLists() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["MODULES"] =
                        linkedMapOf(
                            "label" to "Modules",
                            "type" to "select",
                            "options" to listOf("api", "ui"),
                            "multiple" to "true",
                            "required" to "false",
                        )
                    at("parameters")["SUFFIX"] = linkedMapOf("label" to "Suffix", "type" to "text", "required" to "false")
                    @Suppress("UNCHECKED_CAST")
                    ((at("fields")["artifactIds"] as List<MutableMap<String, Any>>).single())["artifactTokens"] =
                        listOf("{{ PLUGIN_CODE | lower }}", "{{ MODULES }}", "{{ SUFFIX }}")
                },
            )

        val rendered = render(template, EXAMPLE_VALUES + ("MODULES" to listOf("api", "ui")) + ("SUFFIX" to emptyList()))

        assertEquals(
            listOf("core", "api", "ui"),
            rendered.request.artifactIds
                .single()
                .artifactTokens,
        )
        assertEquals(setOf("PLUGIN_CODE", "MODULES", "SUFFIX"), rendered.sources["artifactIds[0].artifactTokens"])
    }

    @Test
    @DisplayName("R5: a CRS or people list keeps the template's order, a parameter's values in its place, without duplicates")
    fun r5Lists() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["EXTRA"] =
                        linkedMapOf("label" to "Labels", "type" to "crs-list", "list" to "labels", "required" to "false")
                    at("fields")["labels"] = listOf("plugin", "{{ EXTRA }}")
                    at("fields")["releaseManager"] = listOf("lead", "{{ COMPONENT_OWNER }}")
                },
            )

        val request = render(template, EXAMPLE_VALUES + ("EXTRA" to listOf("plugin", "ui"))).request

        assertEquals(listOf("plugin", "ui"), request.labels.toList())
        assertEquals(listOf("lead", "jdoe"), request.releaseManager)
    }

    @Test
    @DisplayName("R6: the classification is always the template's")
    fun r6Classification() {
        val request = render().request

        assertEquals(true, request.distributionExternal)
        assertEquals(false, request.distributionExplicit)
        assertEquals(false, request.solution)
    }

    @Test
    @DisplayName("R7: a field still unset takes its default with no source; a field the template sets keeps its value")
    fun r7Defaults() {
        val rendered = render(defaults = EXAMPLE_DEFAULTS + ("baseConfiguration.jira.projectKey" to "OTHER"))

        assertEquals(
            "\$versionPrefix-\$baseVersionFormat",
            rendered.request.baseConfiguration
                ?.jira
                ?.versionFormat,
        )
        assertEquals(emptySet<String>(), rendered.sources["baseConfiguration.jira.versionFormat"])
        assertEquals(
            "PLUGINS",
            rendered.request.baseConfiguration
                ?.jira
                ?.projectKey,
        )
    }

    @Test
    @DisplayName("R2, R7: a field that renders empty is unset and takes its default; one that renders shorter keeps its value")
    fun r7EmptyRenderTakesDefault() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["SUFFIX"] = linkedMapOf("label" to "Suffix", "type" to "text", "required" to "false")
                    at("fields.baseConfiguration.jira")["versionFormat"] = "{{ SUFFIX }}"
                    @Suppress("UNCHECKED_CAST")
                    (at("fields.baseConfiguration")["vcsEntries"] as List<MutableMap<String, Any>>)[0]["branch"] = "release{{ SUFFIX }}"
                },
            )

        val rendered = render(template, EXAMPLE_VALUES + ("SUFFIX" to emptyList()))

        assertEquals(
            "\$versionPrefix-\$baseVersionFormat",
            rendered.request.baseConfiguration
                ?.jira
                ?.versionFormat,
        )
        assertEquals(emptySet<String>(), rendered.sources["baseConfiguration.jira.versionFormat"])
        assertEquals(
            "release",
            rendered.request.baseConfiguration
                ?.vcsEntries
                ?.single()
                ?.branch,
        )
    }

    @Test
    @DisplayName("R7: copyright is defaulted only for an explicit, external template")
    fun r7Copyright() {
        val defaults = EXAMPLE_DEFAULTS + ("copyright" to "Example Corp")

        assertNull(render(defaults = defaults).request.copyright)
        val explicit = parsedTemplate(exampleTemplate().apply { at("classification")["explicit"] = "true" }.withExplicitExternalFields())
        assertEquals("Example Corp", render(explicit, defaults = defaults).request.copyright)
    }

    @Test
    @DisplayName("R7: VCS tag and branch are defaulted only when the build system needs VCS")
    fun r7VcsOnlyWhenNeeded() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("fields.baseConfiguration.build")["buildSystem"] = "PROVIDED"
                    at("fields.baseConfiguration").remove("vcsEntries")
                    remove("overridable")
                },
            )

        assertEquals(null, render(template).request.baseConfiguration?.vcsEntries)
    }

    @Test
    @DisplayName("R8: an override replaces the rendered value of its field, and nothing else")
    fun r8Override() {
        val path = "baseConfiguration.vcsEntries[0].vcsPath"

        val rendered = render(overrides = mapOf(path to listOf("ssh://git@git.example.com/clients/acme/plugin-v2.git")))

        assertEquals(
            "ssh://git@git.example.com/clients/acme/plugin-v2.git",
            rendered.request.baseConfiguration
                ?.vcsEntries
                ?.single()
                ?.vcsPath,
        )
        assertEquals(setOf(path), rendered.overridden)
        assertEquals(emptySet<String>(), rendered.sources[path], "an overridden value came from no parameter")
        assertEquals(render().request.copy(baseConfiguration = null), rendered.request.copy(baseConfiguration = null))
    }

    @Test
    @DisplayName("R8: an override on a path the template does not list as overridable is refused")
    fun r8NotOverridable() {
        assertThrows<IllegalArgumentException> { render(overrides = mapOf("name" to listOf("other"))) }
    }

    @Test
    @DisplayName("SYS-107: a Maven GAV's extension and classifier render into the create request with the coordinate")
    fun `SYS-107 maven extension and classifier`() {
        val request =
            render(
                parsedTemplate(
                    exampleTemplate().apply {
                        at("fields.baseConfiguration")["mavenArtifacts"] =
                            listOf(
                                linkedMapOf(
                                    "groupPattern" to "org.example.plugins.{{ CLIENT_CODE | lower }}",
                                    "artifactPattern" to "{{ PLUGIN_CODE | lower }}",
                                    "extension" to "tgz",
                                    "classifier" to "{{ CLIENT_CODE | lower }}-dist",
                                ),
                            )
                    },
                ),
            ).request

        assertEquals(
            listOf(
                MavenArtifactRequest(
                    groupPattern = "org.example.plugins.acme",
                    artifactPattern = "core",
                    extension = "tgz",
                    classifier = "acme-dist",
                ),
            ),
            request.baseConfiguration?.mavenArtifacts,
        )
    }

    @Test
    @DisplayName("SYS-107: a Maven GAV with no extension or classifier sends neither")
    fun `SYS-107 maven without extension or classifier`() {
        val request = render(parsedTemplate(exampleTemplate().withExplicitExternalFields())).request

        val maven = requireNotNull(request.baseConfiguration?.mavenArtifacts).single()
        assertNull(maven.extension)
        assertNull(maven.classifier)
    }

    @Test
    @DisplayName("SYS-110: VCS entries render into the create request in index order, with their checkout directories")
    fun `SYS-110 vcs entries in index order`() {
        val request =
            render(
                parsedTemplate(
                    exampleTemplate().apply {
                        at("fields.baseConfiguration")["buildWorkingDirectory"] = "plugin"
                        at("fields.baseConfiguration")["vcsEntries"] =
                            listOf(
                                linkedMapOf(
                                    "vcsPath" to "ssh://git@git.example.com/clients/{{ CLIENT_CODE | lower }}/plugin.git",
                                    "checkoutDirectory" to "plugin",
                                ),
                                linkedMapOf(
                                    "vcsPath" to "ssh://git@git.example.com/clients/{{ CLIENT_CODE | lower }}/ui.git",
                                    "branch" to "develop",
                                    "tag" to "ui-\$version",
                                    "checkoutDirectory" to "{{ PLUGIN_CODE | lower }}-ui",
                                ),
                            )
                    },
                ),
            ).request

        assertEquals(
            listOf(
                VcsEntryRequest(
                    vcsPath = "ssh://git@git.example.com/clients/acme/plugin.git",
                    branch = "main",
                    tag = "\$module-\$version",
                    checkoutDirectory = "plugin",
                ),
                VcsEntryRequest(
                    vcsPath = "ssh://git@git.example.com/clients/acme/ui.git",
                    branch = "develop",
                    tag = "ui-\$version",
                    checkoutDirectory = "core-ui",
                ),
            ),
            request.baseConfiguration?.vcsEntries,
        )
        assertEquals("plugin", request.baseConfiguration?.buildWorkingDirectory)
    }

    @Test
    @DisplayName("SYS-110: a VCS entry that renders empty keeps its place, so the entries after it do not shift")
    fun `SYS-110 empty vcs entry keeps its place`() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["UI"] = linkedMapOf("label" to "UI", "type" to "text")
                    at("fields.baseConfiguration")["vcsEntries"] =
                        listOf(
                            linkedMapOf("vcsPath" to "ssh://git@git.example.com/plugin.git"),
                            linkedMapOf("vcsPath" to "{{ UI | kebab }}", "checkoutDirectory" to "{{ UI | kebab }}"),
                            linkedMapOf("vcsPath" to "ssh://git@git.example.com/docs.git", "checkoutDirectory" to "docs"),
                        )
                },
            )

        val request = render(template, values = EXAMPLE_VALUES + ("UI" to listOf("---"))).request

        val entries = requireNotNull(request.baseConfiguration?.vcsEntries)

        assertEquals(listOf("ssh://git@git.example.com/plugin.git", "", "ssh://git@git.example.com/docs.git"), entries.map { it.vcsPath })
        assertEquals("docs", entries[2].checkoutDirectory)
    }

    @Test
    @DisplayName("SYS-110: a last VCS entry that renders empty is kept, not dropped")
    fun `SYS-110 empty last vcs entry is kept`() {
        val template =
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

        val request = render(template, values = EXAMPLE_VALUES + ("UI" to listOf("---"))).request

        assertEquals(
            listOf("ssh://git@git.example.com/plugin.git", ""),
            request.baseConfiguration?.vcsEntries?.map { it.vcsPath },
        )
    }

    @Test
    @DisplayName("SYS-110: component-defaults fill the first VCS entry's branch and tag only")
    fun `SYS-110 further vcs entry takes no defaults`() {
        val request =
            render(
                parsedTemplate(
                    exampleTemplate().apply {
                        at("fields.baseConfiguration")["vcsEntries"] =
                            listOf(
                                linkedMapOf("vcsPath" to "ssh://git@git.example.com/plugin.git"),
                                linkedMapOf("vcsPath" to "ssh://git@git.example.com/ui.git", "checkoutDirectory" to "ui"),
                            )
                    },
                ),
            ).request

        val second = requireNotNull(request.baseConfiguration?.vcsEntries)[1]
        assertNull(second.branch)
        assertNull(second.tag)
    }

    private fun sourcePathTemplate() =
        parsedTemplate(
            exampleTemplate().apply {
                at("fields.baseConfiguration")["vcsEntries"] =
                    listOf(
                        linkedMapOf(
                            "vcsPath" to "ssh://git@git.example.com/plugin.git",
                            "sourcePath" to "clients/{{ CLIENT_CODE | lower }}/plugin",
                        ),
                        linkedMapOf(
                            "vcsPath" to "ssh://git@git.example.com/ui.git",
                            "checkoutDirectory" to "ui",
                            "sourcePath" to "ui/{{ PLUGIN_CODE | lower }}",
                        ),
                    )
                put("overridable", listOf("baseConfiguration.vcsEntries[0].vcsPath", "baseConfiguration.vcsEntries[1].sourcePath"))
            },
        )

    @Test
    @DisplayName("SYS-122: a VCS entry's sourcePath renders into the create request, from its parameters, and an override replaces it")
    fun `SYS-122 source path reaches the request`() {
        val template = sourcePathTemplate()

        val rendered = render(template)

        assertEquals(
            listOf("clients/acme/plugin", "ui/core"),
            rendered.request.baseConfiguration
                ?.vcsEntries
                ?.map { it.sourcePath },
        )
        assertEquals(setOf("CLIENT_CODE"), rendered.sources["baseConfiguration.vcsEntries[0].sourcePath"])
        assertEquals(setOf("PLUGIN_CODE"), rendered.sources["baseConfiguration.vcsEntries[1].sourcePath"])

        val overridden = render(template, overrides = mapOf("baseConfiguration.vcsEntries[1].sourcePath" to listOf("docs/api")))

        assertEquals(
            listOf("clients/acme/plugin", "docs/api"),
            overridden.request.baseConfiguration
                ?.vcsEntries
                ?.map { it.sourcePath },
        )
    }

    @Test
    @DisplayName("SYS-122: a template that sets no sourcePath sends none, next to one that sets it")
    fun `SYS-122 template without source path sends none`() {
        val without = render()
        val with = render(sourcePathTemplate())

        assertEquals(
            listOf(null),
            without.request.baseConfiguration
                ?.vcsEntries
                ?.map { it.sourcePath },
        )
        assertEquals(emptyList<String>(), without.sources.keys.filter { it.endsWith(".sourcePath") })
        assertEquals(
            listOf("clients/acme/plugin", "ui/core"),
            with.request.baseConfiguration
                ?.vcsEntries
                ?.map { it.sourcePath },
        )
    }

    @Test
    @DisplayName("SYS-122: a sourcePath that renders empty leaves the entry's Source Path unset")
    fun `SYS-122 empty source path is unset`() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["UI"] = linkedMapOf("label" to "UI", "type" to "text")
                    at("fields.baseConfiguration")["vcsEntries"] =
                        listOf(linkedMapOf("vcsPath" to "ssh://git@git.example.com/plugin.git", "sourcePath" to "{{ UI | kebab }}"))
                },
            )

        fun sourcePath(ui: String) =
            render(template, values = EXAMPLE_VALUES + ("UI" to listOf(ui)))
                .request.baseConfiguration
                ?.vcsEntries
                ?.single()
                ?.sourcePath

        assertEquals("web-ui", sourcePath("Web UI"))
        assertNull(sourcePath("---"))
    }

    @Test
    @DisplayName("the same input twice renders the same output")
    fun deterministic() {
        assertEquals(render(), render())
    }

    @Test
    @DisplayName("the Jira task key and comment are carried; no profile is named")
    fun changeMetadata() {
        val request = render().request

        assertEquals("PLUGINS-12", request.jiraTaskKey)
        assertEquals("Onboarding ACME", request.changeComment)
        assertNull(request.profile)
    }
}

/** What an explicit, external example needs besides the classification: people and a distribution. */
fun MutableMap<String, Any>.withExplicitExternalFields(): MutableMap<String, Any> =
    apply {
        at("fields")["releaseManager"] = listOf("{{ COMPONENT_OWNER }}")
        at("fields")["securityChampion"] = listOf("security-lead")
        at("fields.baseConfiguration")["mavenArtifacts"] =
            listOf(linkedMapOf("groupPattern" to "org.example.plugins", "artifactPattern" to "{{ PLUGIN_CODE | lower }}"))
    }
