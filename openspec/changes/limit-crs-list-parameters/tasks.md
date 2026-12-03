## 1. Load

- [x] 1.1 Write failing tests in `TemplateCrsListParserTest` (new class, as `TemplateParserTest` is at the detekt size limit): options and max-selection accepted on
      `crs-list`; an option outside a static list; max-selection on a single-value list; default
      outside the options or over max-selection; labels options not checked on load
- [x] 1.2 Implement: `TemplateParameter.CrsList` gains `options` and `maxSelection`;
      `TemplateParameterParser.crsList` checks them
- [x] 1.3 Confirm tests pass (TemplateCrsListParserTest 9, TemplateParserTest 87, ParameterCheckerTest 23, 0 failures)

## 2. Dry run and create

- [x] 2.1 Write failing tests in `ParameterCheckerTest`: P6 for a value outside the options (no
      P7); P9 over max-selection; P7 skipped for an option missing from the dictionary
- [x] 2.2 Write a failing dry-run test: a labels option missing from the dictionary is a template
      problem
- [x] 2.3 Implement: `ParameterChecker.crsList`; a `TemplateProblems` check beside `fixedLabels`,
      called from `TemplateDryRun`
- [x] 2.4 Confirm tests pass (ParameterCheckerTest 26, TemplateDryRunTest 4, TemplateProblemsTest 12,
      0 failures)

## 3. API

- [x] 3.1 Write a failing test in `ComponentTemplateControllerV4Test`: the solution case returns
      `values: [helm, ansible]` and `maxSelection: 1`
- [x] 3.2 Implement: `ComponentTemplateResponse`
- [x] 3.3 Confirm tests pass; regenerate `v4.json` with `generateOpenApiDocs`
      (ComponentTemplateControllerV4Test 35, 0 failures; `v4.json` changes only the `values` description)

## 4. Docs

- [x] 4.1 `functional-spec.md` — the template parameters and load checks
- [x] 4.2 `api-changelog.md` — `options` and `max-selection` on `crs-list`, `maxSelection` in the
      response
- [x] 4.3 `.release-line` — bump per the style guide

## 5. Finalization

- [x] 5.1 `test qualityStatic` and the touched `dbTest` suites green (JDK 21):
  - unit `test` across modules: 2365 tests, 0 failures, 2 skipped (includes `OpenApiV4SpecTest`, the
    `v4.json` drift gate, 1)
  - `ktlintCheck` and `detekt` clean
  - the touched H2 suites under `dbTest`: `ComponentTemplateControllerV4Test` 35,
    `ComponentProfileControllerV4Test` 12, `ProfileOnCreateTest` 18, `AdminComponentProfilesTest` 6,
    `ReloadConfigComponentProfilesTest` 8, `SolutionKeyWithoutProfileTest` 4 — 0 failures
  - left to CI: `:components-registry-automation:test` (cannot resolve `kotlin-test` locally; deploys
    to OKD), `:components-registry-compat-test:test`, and the Postgres suites (no Docker locally)
- [x] 5.2 Review fixes (added on review)
  - [x] 5.2.1 A blank option next to a real one fails the template ("must not contain a blank option");
        `options: []` keeps "required, with at least one option"
  - [x] 5.2.2 A dry-run test for a labels option missing from the dictionary when the chosen option is
        in it: a template problem, and the create does not commit
  - [x] 5.2.3 SYS-115 in `requirements-common.md`; the new tests carry the `SYS-115` prefix
