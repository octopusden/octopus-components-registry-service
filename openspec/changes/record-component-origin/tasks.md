## 0. Before building

- [ ] 0.1 Settle the open questions in `design.md`: the wire shape with the provisioning service's
      owners, and ADR-025 accepted

## 1. Requirements

- [x] 1.1 `SYS-` requirements in `requirements-common.md`, one per spec requirement

## 2. Store and record (Decisions 1–3)

- [x] 2.1 Failing tests, named `SYS-xxx …` with `@DisplayName`:
  - [x] a create from a template stores its id and version
  - [x] a create with a profile stores its id and no version
  - [x] a create without a profile stores no origin
  - [x] a template dry run stores nothing
- [x] 2.2 Migration `V14__add_component_origin.sql` (next free number); `schema-spec.md`
- [x] 2.3 `ComponentOrigin` embeddable on `ComponentEntity`
- [x] 2.4 `createComponent(request, origin)`; `TemplateDryRun` passes the template origin

## 3. Return and protect (Decision 4)

- [x] 3.1 Failing tests:
  - [x] `GET /rest/api/4/components/{id}` returns `origin` for a template, a profile and none
  - [x] an `origin` in a create body is ignored
  - [x] an update, with or without an `origin` in the body, keeps the origin
- [x] 3.2 `origin` on `ComponentDetailResponse`, mapped in `V4Mappers`
- [x] 3.3 Regenerate `openapi/v4.json`; entry in `api-changelog.md`

## 4. Docs and verify

- [x] 4.1 `functional-spec.md` and the `add-component-templates` spec: the component keeps its
      origin
- [x] 4.2 Mark the `SYS-` requirements ✅ with their test methods
- [x] 4.3 `./gradlew build` green, and `dbTest` for the integration tests
