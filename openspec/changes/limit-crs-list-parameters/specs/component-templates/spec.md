## Purpose

Changes to the component templates specification: a `crs-list` parameter limited to some values
of its list, and to a number of choices.

## ADDED Requirements

### Requirement: Limited crs-list parameters on load

A `crs-list` parameter SHALL accept `options`, a non-empty list of distinct values, and, for the
`labels` list only, `max-selection`, a positive number. Its `default` SHALL be among the options
and within `max-selection`. Each option of `build-systems` or `escrow-generation` SHALL be in that
list on load; options of `labels` SHALL NOT be checked on load.

#### Scenario: Solution deployment type
- **WHEN** a template has a parameter `type: crs-list`, `list: labels`,
  `options: [helm, ansible]`, `max-selection: 1`
- **THEN** the template loads, whatever the labels dictionary holds

#### Scenario: Option not in a static list
- **WHEN** a template has `list: build-systems` and `options: [MAVEN, MAVN]`
- **THEN** the template fails on load: `'MAVN' is not in the build-systems list`

#### Scenario: Max selection on a single-value list
- **WHEN** a template has `list: build-systems` and `max-selection: 1`
- **THEN** the template fails on load: `max-selection` applies only to the labels list

#### Scenario: Default outside the options
- **WHEN** a `crs-list` parameter's `default` is not among its options
- **THEN** the template fails on load

### Requirement: Limited crs-list parameters on dry run and describe

A dry run or create SHALL reject a value outside a `crs-list` parameter's options (P6) and more
values than its `max-selection` (P9), and SHALL report each `labels` option missing from the
labels dictionary as a template problem. The describe endpoint SHALL return the options as
`values` and return `maxSelection`. A `crs-list` without `options` SHALL behave as before.

#### Scenario: Describe
- **WHEN** `GET /rest/api/4/component-templates/{id}` is called for the solution template
- **THEN** the parameter has `values: [helm, ansible]`, in configured order, and `maxSelection: 1`

#### Scenario: Value outside the options
- **WHEN** a dry run sends a label in the dictionary but not among the options
- **THEN** it fails P6 for that parameter, and not P7

#### Scenario: Too many values
- **WHEN** a dry run sends `helm` and `ansible` for a parameter with `max-selection: 1`
- **THEN** it fails P9 for that parameter

#### Scenario: Labels option missing from the dictionary
- **WHEN** a template's `labels` options include `helm` and `helm` is not in the dictionary
- **THEN** every dry run reports a template problem: `'helm' is not in the labels dictionary`
- **AND** a dry run that sends `helm` does not fail P7 for it
