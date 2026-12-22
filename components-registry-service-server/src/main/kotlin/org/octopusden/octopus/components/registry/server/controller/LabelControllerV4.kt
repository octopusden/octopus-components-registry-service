package org.octopusden.octopus.components.registry.server.controller

import jakarta.validation.Valid
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.dto.v4.LabelCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.LabelResponse
import org.octopusden.octopus.components.registry.server.dto.v4.LabelUpdateRequest
import org.octopusden.octopus.components.registry.server.service.LabelService
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@ConditionalOnDatabaseEnabled
@RestController
@RequestMapping("rest/api/4/labels")
class LabelControllerV4(
    private val labelService: LabelService,
) {
    @GetMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('ACCESS_COMPONENTS')")
    fun getLabels(): List<LabelResponse> = labelService.findAll()

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(
        "@permissionEvaluator.hasPermission('ACCESS_COMPONENTS') " +
            "and @permissionEvaluator.canEditMetadata()",
    )
    fun createLabel(
        @Valid @RequestBody request: LabelCreateRequest,
    ): LabelResponse = labelService.create(request)

    @PatchMapping("/{id}")
    @PreAuthorize(
        "@permissionEvaluator.hasPermission('ACCESS_COMPONENTS') " +
            "and @permissionEvaluator.canEditMetadata()",
    )
    fun updateLabel(
        @PathVariable id: UUID,
        @Valid @RequestBody request: LabelUpdateRequest,
    ): LabelResponse = labelService.update(id, request)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(
        "@permissionEvaluator.hasPermission('ACCESS_COMPONENTS') " +
            "and @permissionEvaluator.canEditMetadata()",
    )
    fun deleteLabel(
        @PathVariable id: UUID,
    ) {
        labelService.delete(id)
    }
}
