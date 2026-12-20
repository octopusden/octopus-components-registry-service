package org.octopusden.octopus.escrow.configuration.model

import groovy.transform.TypeChecked

@TypeChecked
class EscrowModule {

    String moduleName

    List<EscrowModuleConfig> moduleConfigurations = new ArrayList<>()

    /**
     * Component-level scalar representative (ADR-018 decoupled model): the config whose component-level
     * scalars (escrow, owner, RM/SC, distribution, ...) the controllers expose on the non-versioned wire
     * DTO. The DB resolver sets this to the resolved BASE / all-versions config so the representative is
     * decoupled from how the version ranges are enumerated — `moduleConfigurations[0]` is NO LONGER the
     * implicit source of that truth. Left null by the legacy in-memory loader, whose `moduleConfigurations`
     * is already in DSL-declaration order; controllers fall back to `moduleConfigurations[0]` then.
     */
    EscrowModuleConfig componentLevelConfiguration = null

    /**
     * The component-level `distribution.external` as the Git DSL declares it, before any version range overrides it.
     * Null for modules not built by the loader. Kept apart from componentLevelConfiguration, which controllers read as the
     * component's DTO source, so setting it does not change what the v1-v3 DTOs expose.
     */
    Boolean componentLevelExternal = null

    @Override
    String toString() {
        return "EscrowModule{" +
                "componentName='" + moduleName + '\'' +
                ", moduleConfigurations=" + moduleConfigurations +
                ", componentLevelConfiguration=" + componentLevelConfiguration +
                '}'
    }
}
