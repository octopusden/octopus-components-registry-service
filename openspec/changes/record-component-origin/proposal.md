## Why

- A creator chooses the kind of component when they pick a Create-component profile or a component
  template, but the component keeps no link to that choice.
- Component provisioning (repositories and build chain, in a separate provisioning service) selects
  what to create by that choice. It needs the registry to say which profile or template each
  component was created from, so that no caller names a provisioning configuration by hand.
- This change records that choice as the component's **origin** and returns it. What gets created
  for an origin is the provisioning service's concern, not the registry's.
- The decision is [ADR-025](../../../docs/registry/adr/025-component-provisioning.md), decision 2.
  This change is the registry's contract for it.

## What Changes

- A component's origin is a **profile** (by id; profiles have no version) or a **component
  template** (by id and version). A component with neither has no origin.
- A create from a template records the template's id and version. A create that names a `profile`
  records that profile. Any other create records nothing.
- The v4 component detail gains `origin`, `null` when there is none. v1, v2 and v3 are unchanged.
- No request sets or changes the origin.
- `add-component-templates` states that a component keeps no link to its template. This change
  reverses that.

## Affected areas

- `components-registry-service-server`: a Flyway migration, `ComponentEntity`,
  `ComponentManagementService.createComponent`, `TemplateDryRun` and its wiring, the v4 detail DTO
  and mapper.
- v4 contract change → `api-changelog.md`, regenerated `v4.json`.
- `schema-spec.md`, `functional-spec.md`, new `SYS-` requirements, the `add-component-templates`
  spec.

## Out of scope

- Backfilling the origin of existing components (a separate one-off migration).
- What to create for an origin.
- The origin in list or summary views, or filtering by it.
- The origin in the published Feign clients. The provisioning service reads the v4 component
  detail, which it already needs for `canEdit` (ADR-025, decision 3).

## Rollout note

- The migration only adds nullable columns; existing components get no origin. No service-config
  change.
