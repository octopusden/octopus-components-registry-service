package org.octopusden.octopus.components.registry.server.service.impl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentDetailResponse
import org.octopusden.octopus.components.registry.server.model.ComponentTemplate
import org.octopusden.octopus.components.registry.server.service.impl.ActiveStatus
import org.octopusden.octopus.components.registry.server.support.EXAMPLE_DEFAULTS
import org.octopusden.octopus.components.registry.server.support.at
import org.octopusden.octopus.components.registry.server.support.exampleTemplate
import org.octopusden.octopus.components.registry.server.support.parsedTemplate
import org.octopusden.octopus.components.registry.server.util.TemplateFields
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.AbstractPlatformTransactionManager
import org.springframework.transaction.support.DefaultTransactionStatus
import java.sql.SQLException

/** Begins, commits and rolls back nothing: the dry run's transaction handling is not under test here. */
private class NoTransactions : AbstractPlatformTransactionManager() {
    override fun doGetTransaction(): Any = Any()

    override fun doBegin(
        transaction: Any,
        definition: TransactionDefinition,
    ) = Unit

    override fun doCommit(status: DefaultTransactionStatus) = Unit

    override fun doRollback(status: DefaultTransactionStatus) = Unit
}

class TemplateDryRunTest {
    private fun dryRun(create: (ComponentCreateRequest) -> ComponentDetailResponse) =
        TemplateDryRun(
            parameters = ParameterChecker({ list -> TemplateFields.staticValues(list) ?: setOf("plugin") }) { ActiveStatus.ACTIVE },
            lists = { list -> TemplateFields.staticValues(list) ?: setOf("plugin") },
            defaults = { EXAMPLE_DEFAULTS },
            create = { request, _ -> create(request) },
            transactionManager = NoTransactions(),
        )

    private fun run(
        failure: RuntimeException,
        template: ComponentTemplate = parsedTemplate(),
        parameters: Map<String, List<String>> = emptyMap(),
    ) = runCreating({ throw failure }, template, parameters)

    private fun runCreating(
        create: (ComponentCreateRequest) -> ComponentDetailResponse,
        template: ComponentTemplate = parsedTemplate(),
        parameters: Map<String, List<String>> = emptyMap(),
    ): TemplateRun {
        val input =
            TemplateInput(
                parameters =
                    mapOf(
                        "CLIENT_CODE" to listOf("ACME"),
                        "PLUGIN_CODE" to listOf("CORE"),
                        "PLUGIN_NAME" to listOf("Core API"),
                    ) + parameters,
            )
        return dryRun(create).run(template, input, caller = "jdoe", commit = true)
    }

    @Test
    @DisplayName("Decision 8: a unique-key race in today's create is a problem on name, not an error response")
    fun uniqueKeyRaceIsAProblem() {
        val run = run(DataIntegrityViolationException("could not execute statement", SQLException("duplicate key", "23505")))

        assertFalse(run.valid)
        assertEquals(listOf("name"), run.problems.single().fields)
        assertEquals(setOf("CLIENT_CODE", "PLUGIN_CODE"), run.problems.single().parameters)
    }

    @Test
    @DisplayName("any other integrity failure, such as a value too long, is a problem on no field, worded as today's create words it")
    fun otherIntegrityFailureNamesNoField() {
        val run = run(DataIntegrityViolationException("could not execute statement", SQLException("value too long", "22001")))

        assertFalse(run.valid)
        val problem = run.problems.single()
        assertEquals(emptyList<String>(), problem.fields)
        assertEquals(emptySet<String>(), problem.parameters)
        assertFalse(problem.templateProblem)
        assertEquals("Data integrity violation: duplicate or invalid data", problem.message)
    }

    @Test
    @DisplayName("SYS-110: a VCS entry whose vcsPath rendered empty is a dry-run problem naming the field and its parameters")
    fun `SYS-110 dry run reports an empty vcs path`() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["UI"] = linkedMapOf("label" to "UI", "type" to "text")
                    at("fields.baseConfiguration")["vcsEntries"] =
                        listOf(
                            linkedMapOf("vcsPath" to "ssh://git@git.example.com/plugin.git"),
                            linkedMapOf("vcsPath" to "{{ UI | kebab }}", "checkoutDirectory" to "ui"),
                        )
                },
            )

        val run = run(IllegalArgumentException("Invalid version range: '[1,'"), template, mapOf("UI" to listOf("---")))

        val problem = run.problems.single { it.fields == listOf("baseConfiguration.vcsEntries[1].vcsPath") }
        assertEquals(setOf("UI"), problem.parameters)
    }

    @Test
    @DisplayName(
        "SYS-115: a chosen labels option missing from the dictionary passes the parameter checks and is a template problem, with no commit",
    )
    fun `SYS-115 chosen labels option missing from dictionary`() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["SOLUTION"] =
                        linkedMapOf("label" to "Solution", "type" to "crs-list", "list" to "labels", "options" to listOf("helm", "plugin"))
                    at("fields")["labels"] = "{{ SOLUTION }}"
                },
            )

        val run = run(IllegalArgumentException("not reached by a commit"), template, mapOf("SOLUTION" to listOf("helm")))

        assertEquals(emptyList<ParameterProblem>(), run.parameterProblems)
        val problem = run.problems.single { it.templateProblem }
        assertEquals(listOf("labels"), problem.fields)
        assertEquals("labels: 'helm' is not in the labels dictionary", problem.message)
        assertEquals(null, run.created)
    }

    @Test
    @DisplayName(
        "SYS-115: a labels option missing from the dictionary is a template problem even when the chosen option is in it; nothing commits",
    )
    fun `SYS-115 unchosen labels option missing from dictionary`() {
        val template =
            parsedTemplate(
                exampleTemplate().apply {
                    at("parameters")["SOLUTION"] =
                        linkedMapOf("label" to "Solution", "type" to "crs-list", "list" to "labels", "options" to listOf("helm", "plugin"))
                    at("fields")["labels"] = "{{ SOLUTION }}"
                },
            )

        val run = runCreating({ mock(ComponentDetailResponse::class.java) }, template, mapOf("SOLUTION" to listOf("plugin")))

        assertEquals(emptyList<ParameterProblem>(), run.parameterProblems)
        assertEquals("labels: 'helm' is not in the labels dictionary", run.problems.single().message)
        assertEquals(null, run.created)
    }
}
