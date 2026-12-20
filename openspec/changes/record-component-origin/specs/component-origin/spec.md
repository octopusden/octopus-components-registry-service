## Purpose

A component's origin: the Create-component profile, or the component template and its version,
that the component was created from. The decision is ADR-025, decision 2.

## ADDED Requirements

### Requirement: The origin is recorded at the create

A create from a component template SHALL record the template's id and version as the origin.

A create that names a non-blank `profile` SHALL record that profile's id as the origin, with no
version.

Any other create SHALL record no origin. A dry run SHALL record nothing.

The origin SHALL stay as recorded when the profile or template is later changed or removed.

#### Scenario: Created from a template
- **WHEN** `POST /rest/api/4/component-templates/client-solution/components?dryRun=false` creates a
  component, and the template's version is 3
- **THEN** the component's origin is template `client-solution`, version 3

#### Scenario: Created with a profile
- **WHEN** `POST /rest/api/4/components` with `profile: regular-external` creates a component
- **THEN** the component's origin is profile `regular-external`, with no version

#### Scenario: Created without a profile
- **WHEN** `POST /rest/api/4/components` without `profile` creates a component
- **THEN** the component has no origin

### Requirement: The v4 detail returns the origin

The v4 component detail SHALL include `origin`:

- `{ "type": "PROFILE", "id": <profile id>, "version": null }` for a profile;
- `{ "type": "COMPONENT_TEMPLATE", "id": <template id>, "version": <version> }` for a template;
- `null` when the component has no origin.

The v1, v2 and v3 responses SHALL NOT change.

#### Scenario: Read a component created from a template
- **WHEN** `GET /rest/api/4/components/{id}` reads a component created from template
  `client-solution` at version 3
- **THEN** `origin` is `{ "type": "COMPONENT_TEMPLATE", "id": "client-solution", "version": 3 }`

### Requirement: No request sets or changes the origin

An `origin` field in a create or update body SHALL be ignored, and an update SHALL keep the stored
origin.

#### Scenario: Origin in a create body
- **WHEN** `POST /rest/api/4/components` carries an `origin` and no `profile`
- **THEN** the component is created with no origin

#### Scenario: Update keeps the origin
- **WHEN** a component created from template `client-solution` at version 3 is updated, with or
  without an `origin` in the body
- **THEN** its origin is still `client-solution` at version 3
