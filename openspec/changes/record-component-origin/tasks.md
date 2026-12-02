## 0. Before building

- [ ] 0.1 Settle the open questions in `design.md`: the wire shape with the provisioning service's
      owners, and ADR-025 accepted

## 1. Requirements

- [ ] 1.1 `SYS-` requirements in `requirements-common.md`, one per spec requirement

## 2. Store and record (Decisions 1–3)

- [ ] 2.1 Failing tests, named `SYS-xxx …` with `@DisplayName`:
  - [ ] a create from a template stores its id and version
  - [ ] a create with a profile stores its id and no version
  - [ ] a create without a profile stores no origin
  - [ ] a template dry run stores nothing
- [ ] 2.2 Migration `V14__add_component_origin.sql` (next free number); `schema-spec.md`
- [ ] 2.3 `ComponentOrigin` embeddable on `ComponentEntity`
- [ ] 2.4 `createComponent(request, origin)`; `TemplateDryRun` passes the template origin

## 3. Return and protect (Decision 4)

- [ ] 3.1 Failing tests:
  - [ ] `GET /rest/api/4/components/{id}` returns `origin` for a template, a profile and none
  - [ ] an `origin` in a create body is ignored
  - [ ] an update, with or without an `origin` in the body, keeps the origin
- [ ] 3.2 `origin` on `ComponentDetailResponse`, mapped in `V4Mappers`
- [ ] 3.3 Regenerate `openapi/v4.json`; entry in `api-changelog.md`

## 4. Docs and verify

- [ ] 4.1 `functional-spec.md` and the `add-component-templates` spec: the component keeps its
      origin
- [ ] 4.2 Mark the `SYS-` requirements ✅ with their test methods
- [ ] 4.3 `./gradlew build` green
