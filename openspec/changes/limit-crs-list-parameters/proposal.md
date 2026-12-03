## Why

- A template can need a label from a fixed set: a solution's deployment type is `helm` or
  `ansible`, exactly one. ADR-025 picks the repository template by that label (`byLabel`).
- Today a `crs-list` parameter offers its whole list, so a user can pick any label, or several.
- A `select` can't be used instead: the `labels` field takes only a `crs-list` of the labels list.

## What Changes

- `crs-list` takes `options`: the values of its list the parameter allows.
  - `build-systems`, `escrow-generation`: each option is checked on load.
  - `labels`: options are checked by the dry run, as fixed labels are; an option missing from the
    labels dictionary is a template problem.
- `crs-list` takes `max-selection`, for the `labels` list only (the other lists take one value).
- `default` must be among the options and within `max-selection`.
- The dry run and create reject a value outside the options (P6) and more values than
  `max-selection` (P9), as for `select`.
- `GET /rest/api/4/component-templates/{id}` returns the options, in configured order, as `values`,
  and returns `maxSelection`. A `crs-list` without options is unchanged.

## Affected areas

- `components-registry-service-server`: `TemplateParameter.CrsList`, `TemplateParameterParser`,
  `ParameterChecker`, `TemplateProblems`, `TemplateDryRun`, `ComponentTemplateResponse`.
- Docs: `functional-spec.md` (templates), `api-changelog.md`, `openapi/v4.json`.
- Additive: an existing template loads and behaves as before.

## Out of scope

- Adding `helm` and `ansible` to each environment's labels dictionary: environment setup.
- Showing a limited labels parameter as a single choice in the Portal: a Portal change.
- Overrides: a `labels` override is checked against the dictionary only, as today.
