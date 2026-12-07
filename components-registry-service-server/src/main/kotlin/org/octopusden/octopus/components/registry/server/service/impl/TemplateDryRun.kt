package org.octopusden.octopus.components.registry.server.service.impl

import org.octopusden.octopus.components.registry.core.exceptions.CrossComponentConflictException
import org.octopusden.octopus.components.registry.core.exceptions.NotFoundException
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentDetailResponse
import org.octopusden.octopus.components.registry.server.entity.ComponentOrigin
import org.octopusden.octopus.components.registry.server.model.ComponentTemplate
import org.octopusden.octopus.components.registry.server.model.TemplateList
import org.octopusden.octopus.components.registry.server.service.ListValues
import org.octopusden.octopus.components.registry.server.util.RenderedTemplate
import org.octopusden.octopus.components.registry.server.util.TemplateProblem
import org.octopusden.octopus.components.registry.server.util.TemplateProblems
import org.octopusden.octopus.components.registry.server.util.TemplateRenderer
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.server.ResponseStatusException
import java.sql.SQLException

/** What a creator sends: values by parameter, overrides by template path, and today's change metadata. */
data class TemplateInput(
    val parameters: Map<String, List<String>> = emptyMap(),
    val overrides: Map<String, List<String>> = emptyMap(),
    val jiraTaskKey: String? = null,
    val changeComment: String? = null,
)

/**
 * The outcome of a dry run or a create. [rendered] is absent when a parameter check failed;
 * [created] is present only for a create that committed.
 */
data class TemplateRun(
    val parameterProblems: List<ParameterProblem>,
    val rendered: RenderedTemplate?,
    val problems: List<TemplateProblem>,
    val created: ComponentDetailResponse?,
) {
    val valid: Boolean
        get() = parameterProblems.isEmpty() && problems.isEmpty()
}

/**
 * Runs a template through the dry-run steps (Decision 8): parameter checks, rendering, the
 * template's rules, VCS paths that rendered empty, fixed labels and override values, then today's [create] on the rendered
 * request. The create runs in its own transaction, rolled back unless [run] is asked to commit
 * and nothing failed before it, so a dry run and a create cannot drift apart.
 *
 * A failure of today's create is reported as a problem: a 400, 403, 404, 409 or 422 it throws,
 * and a unique-index violation from a concurrent create; any other exception propagates. An
 * override on a path the template does not list is refused with [IllegalArgumentException]
 * before anything runs. Who may run or override a template is the
 * caller's check, not this one's.
 */
class TemplateDryRun(
    private val parameters: ParameterChecker,
    private val lists: ListValues,
    private val defaults: () -> Map<String, String>,
    private val create: (ComponentCreateRequest, ComponentOrigin) -> ComponentDetailResponse,
    transactionManager: PlatformTransactionManager,
) {
    private val transactions = TransactionTemplate(transactionManager)

    fun run(
        template: ComponentTemplate,
        input: TemplateInput,
        caller: String,
        commit: Boolean,
    ): TemplateRun {
        input.overrides.keys.firstOrNull { it !in template.overridable }?.let {
            throw IllegalArgumentException("$it: not overridable in template '${template.id}'")
        }
        val checked = parameters.check(template, input.parameters, caller)
        if (checked.problems.isNotEmpty()) return TemplateRun(checked.problems, null, emptyList(), null)
        val rendered =
            TemplateRenderer.render(template, checked.values, input.overrides, defaults(), input.jiraTaskKey, input.changeComment)
        val labels = lists.values(TemplateList.LABELS)
        val beforeCreate =
            TemplateProblems.rules(template, rendered) +
                TemplateProblems.blankVcsPaths(template, rendered) +
                TemplateProblems.fixedLabels(template, labels) +
                TemplateProblems.optionLabels(template, labels) +
                parameters.checkOverrides(input.overrides)
        val commits = commit && beforeCreate.isEmpty()
        val origin = ComponentOrigin.template(template.id, template.version)
        return when (val outcome = createStep(rendered.request, origin, commits)) {
            is CreateOutcome.Created -> TemplateRun(emptyList(), rendered, beforeCreate, outcome.component.takeIf { commits })
            is CreateOutcome.Failed ->
                TemplateRun(emptyList(), rendered, beforeCreate + TemplateProblems.create(template, outcome.message, rendered), null)
        }
    }

    private sealed interface CreateOutcome {
        data class Created(
            val component: ComponentDetailResponse,
        ) : CreateOutcome

        data class Failed(
            val message: String,
        ) : CreateOutcome
    }

    private fun createStep(
        request: ComponentCreateRequest,
        origin: ComponentOrigin,
        commit: Boolean,
    ): CreateOutcome =
        try {
            // Rollback-only on the outer status rolls back silently; a failure thrown out of the
            // create rolls back through the template, so neither path leaves anything written.
            val component =
                transactions.execute { status ->
                    if (!commit) status.setRollbackOnly()
                    create(request, origin)
                }
            CreateOutcome.Created(checkNotNull(component))
        } catch (e: IllegalArgumentException) {
            CreateOutcome.Failed(e.message.orEmpty())
        } catch (e: ResponseStatusException) {
            CreateOutcome.Failed(e.reason ?: e.message.orEmpty())
        } catch (e: CrossComponentConflictException) {
            CreateOutcome.Failed(e.message.orEmpty())
        } catch (e: NotFoundException) {
            CreateOutcome.Failed(e.message.orEmpty())
        } catch (e: DataIntegrityViolationException) {
            CreateOutcome.Failed(integrityFailure(e))
        }

    /**
     * A unique violation means another create took the key or display name after today's checks
     * passed; a run again names the field through the usual check. Anything else — a value too
     * long, a CHECK or NOT NULL — is deterministic, so it is worded as today's create words it.
     */
    private fun integrityFailure(e: DataIntegrityViolationException): String {
        val uniqueViolation =
            generateSequence<Throwable>(e) { it.cause.takeIf { cause -> cause !== it } }
                .filterIsInstance<SQLException>()
                .any { it.sqlState == UNIQUE_VIOLATION }
        return if (uniqueViolation) {
            log.warn("template create lost a race on a unique index: {}", e.mostSpecificCause.message)
            "name: another component with this key or display name was saved at the same moment; run again to see which"
        } else {
            log.warn("template create failed a database constraint: {}", e.mostSpecificCause.message)
            "Data integrity violation: duplicate or invalid data"
        }
    }

    private companion object {
        val log: Logger = LoggerFactory.getLogger(TemplateDryRun::class.java)
        const val UNIQUE_VIOLATION = "23505"
    }
}
