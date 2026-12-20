## Context

- Profiles and templates are entries of one catalogue, `components-registry.component-profiles`,
  keyed by id. A template has `version: Int`; a profile has none.
- `ComponentManagementService.createComponent(request)` has two callers:
  - `ComponentControllerV4` (`POST /rest/api/4/components`). `request.profile` is optional; when it
    is given, `ProfileCreateCheck` rejects an unknown, failed or unavailable profile.
  - `TemplateDryRun`, wired in `ComponentTemplatesConfig`, for a create from a template. The
    rendered request carries neither the template id nor its version, and never sets `profile`. A
    dry run rolls back.
- Jackson ignores unknown fields in a request body.

## Decisions

### 1. Three nullable columns on `components`

- `origin_type` (`PROFILE` | `COMPONENT_TEMPLATE`), `origin_id`, `origin_version`.
- No foreign key: the catalogue lives in configuration, and the origin records what happened at
  the create even if the entry is later changed or removed.
- No CHECK constraint: there is one write path, and `ComponentOrigin` (decision 2) only builds
  valid values.

### 2. `ComponentOrigin` is an embeddable value, set only at the create

- `@Embeddable ComponentOrigin(type, id, version)` on `ComponentEntity`, built only through
  `profile(id)` and `template(id, version)`.
- The update path never touches it.

### 3. The origin comes from the caller of `createComponent`, never from the body

- `createComponent(request, origin: ComponentOrigin? = null)`.
- `TemplateDryRun` passes `ComponentOrigin.template(template.id, template.version)`.
- Without an origin argument, `createComponent` uses `ComponentOrigin.profile(id)` for a non-blank
  `request.profile`, after `ProfileCreateCheck` has passed.
- Rejected: an `origin` field on the create request. Any caller could then claim any origin, and
  the origin decides what gets provisioned.

### 4. Wire shape

```json
"origin": { "type": "COMPONENT_TEMPLATE", "id": "client-solution", "version": 3 }
"origin": { "type": "PROFILE", "id": "regular-external", "version": null }
"origin": null
```

On `ComponentDetailResponse` only.

## Risks / Trade-offs

- A profile id that is removed and later reused points old components at the new meaning.
  Accepted: ids are administrator-chosen configuration keys.

## Open Questions

1. **Wire shape.** Do the provisioning service's owners accept `type` / `id` / `version`?
   ADR-025's catalogue writes origins as `{ profile: <id> }` / `{ componentTemplate: <id> }`,
   with no version.
2. **ADR-025 is still Proposed.** It reverses `add-component-templates`' "no link to the
   template"; build once it is accepted.
