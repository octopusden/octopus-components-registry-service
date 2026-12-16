## Purpose

Component templates: `kind: template` entries under `components-registry.component-profiles` in
service-config. This specification covers:

- the keys a template accepts, and the checks run when it is loaded;
- describing a template's parameters;
- checking the values a creator submits;
- rendering a template into a create request;
- the dry run, and creating a component from a template;
- overrides;
- the administrator read of every configured entry.

Who counts as Delivery & Support is not covered here.

## ADDED Requirements

### Requirement: Template keys

A template entry SHALL accept only the keys in the tables below.

Template keys:

| Key | Required | Allowed values |
|---|---|---|
| `kind` | Yes | `template` |
| `title`, `description` | Yes | Non-blank text |
| `order` | Yes | Whole number |
| `version` | Yes | Whole number above 0 |
| `classification.external`, `classification.explicit` | Yes | `true`, `false` |
| `classification.solution` | No, default `false` | `true`, `false`; `true` requires `external` and `explicit` both `true` |
| `parameters` | No | Map of parameter name → parameter |
| `fields` | Yes | Map of field path → value |
| `overridable` | No | List of field paths |
| `rules` | No | Field rules, as for a profile |

Parameter keys:

| Key | Applies to | Required | Allowed values |
|---|---|---|---|
| `label` | All | Yes | Non-blank text |
| `hint` | All | No | Text |
| `type` | All | Yes | `text`, `select`, `crs-list`, `person` |
| `required` | All | No, default `true` | `true`, `false` |
| `multiple` | `select`, `person` | No, default `false` | `true`, `false` |
| `options` | `select` | Yes | Non-empty list of distinct texts |
| `max-selection` | `select` with `multiple: true` | No | Whole number above 0 |
| `list` | `crs-list` | Yes | `build-systems`, `escrow-generation`, `labels`; `labels` takes several values, the others one |
| `pattern` | `text` | No | A regular expression that compiles |
| `message` | `text` | No | Text shown when `pattern` fails |
| `max-length` | `text` | No | Whole number above 0 |
| `default` | All | No | A value valid for the parameter; for `person`, a login or `current-user` |

Only `options` and `default` SHALL be written as a list; any other key written as one SHALL be a
problem, not ignored.

A template id SHALL be lowercase letters, digits and `-`, as a profile id is. A parameter name SHALL
be upper-case letters, digits and `_`, starting with a letter.

Field paths, the fixed value each field kind accepts, and the parameter types that may fill it:

| Field kind | Paths | Fixed value | Parameter types accepted |
|---|---|---|---|
| Free text | The field-rule paths of the profiles specification; `vcsPath`, `branch`, `tag`, `checkoutDirectory` and `sourcePath` of any `baseConfiguration.vcsEntries[i]`; `baseConfiguration.buildWorkingDirectory` | Text | `text`; single-value `select`; `crs-list` of `build-systems` or `escrow-generation`. Any of these as `{{ NAME }}`, with or without a filter and text around it |
| CRS value | `baseConfiguration.build.buildSystem`, `baseConfiguration.escrow.generation` | A value of that list | `crs-list` of the same list, as exactly `{{ NAME }}` |
| Person | `componentOwner` | A login | Single-value `person`, as exactly `{{ NAME }}` |
| Free-text list | `artifactIds[0].artifactTokens` | Items of text | Per item: what free text accepts, or a multi-value `select` as exactly `{{ NAME }}` |
| CRS list | `labels` | Labels | Per item: `crs-list` of `labels`, as exactly `{{ NAME }}` |
| People list | `releaseManager`, `securityChampion` | Logins | Per item: `person`, single- or multi-value, as exactly `{{ NAME }}` |
| Fixed choice | `artifactIds[0].mode`, `baseConfiguration.packages[0].packageType` | A value of its static list | None |

Expressions are a small subset of Jinja syntax. Only these SHALL be accepted:

| Expression | Meaning |
|---|---|
| `{{ NAME }}` | The parameter's value |
| `{{ NAME \| lower }}` | The value in lower case |
| `{{ NAME \| upper }}` | The value in upper case |
| `{{ NAME \| title }}` | Split on `-`, `_` and whitespace, each non-empty word capitalized and lower-cased otherwise, joined with a single space; an empty or all-separator value gives an empty string |
| `{{ NAME \| kebab }}` | Lower case, each run of characters outside ASCII letters and digits replaced by `-`, the result trimmed of leading and trailing `-`; an empty or all-separator value gives an empty string |

- Spaces inside the braces are optional.
- Any other Jinja construct SHALL fail the template on load: a `{% … %}` tag, a `{# … #}` comment,
  another filter, or an expression other than a parameter name.

There is no `client-codes` list. A template that offers client codes SHALL list them as the
`options` of a `select` parameter.

A VCS entry index SHALL be written without leading zeros. Only the first entry's `vcsPath`, `branch`
and `tag` are field-rule paths; the other VCS paths and `baseConfiguration.buildWorkingDirectory` are
for templates only, and a rule naming one SHALL fail the template, as any path outside the rule
paths does.

#### Scenario: Example template
- **WHEN** the configuration holds the design's example template next to valid regular profiles
- **THEN** the template is live

#### Scenario: Unknown key
- **WHEN** a template or one of its parameters has a key not in the tables, such as `maintainer`
- **THEN** the template is failed with a problem naming the key

#### Scenario: Ask is not a template classification
- **WHEN** a template has `classification.explicit: ask`
- **THEN** the template is failed with a problem naming `classification.explicit`

#### Scenario: Jinja tag
- **WHEN** a field holds `{% if REGION %}eu-{% endif %}{{ CLIENT_CODE | lower }}`
- **THEN** the template is failed with a problem naming the field

#### Scenario: Client code list
- **WHEN** a template has a `crs-list` parameter with `list: client-codes`
- **THEN** the template is failed with a problem naming the parameter and `list`

### Requirement: Every template is checked on load

On every load and reload, the registry SHALL check each template:

- When any check below fails, the template SHALL be marked failed.
- Every problem found SHALL be reported, each naming the parameter or field concerned.
- A failed template SHALL NOT be offered.
- A failed template SHALL NOT stop the load or the reload.
- A template, live or failed, SHALL count as a configured entry: a subtree that holds templates and
  no `regular` profile SHALL NOT be usable, as the profiles specification states.

Parameter checks:

| Check | Fails when |
|---|---|
| Name and keys | A name, key, type or list is outside the tables, or a key does not apply to the parameter's type, such as `options` on a `text` parameter |
| `multiple` | It is set on a `text` or `crs-list` parameter |
| Options | A `select` has no options, or repeats one |
| Settings | A `pattern` does not compile; `max-length` or `max-selection` is not a whole number above 0 |
| Default | It is not a valid value for the parameter |
| Use | No field uses the parameter |

Field checks:

| Check | Fails when |
|---|---|
| Path | The path is not in the field table |
| Parameter | The field uses a parameter the template does not define |
| Kind | The field kind does not accept the parameter, as the field table says: a Person never goes into free text, and a multi-value parameter only into a list |
| Whole value | A CRS value, a Person, or an item of a CRS list or people list has text around `{{ NAME }}`, or a filter |
| Filter | A filter other than `lower`, `upper`, `title` or `kebab` is used |
| Fixed value | A fixed value is not in its static list: build systems, escrow generation modes, fixed choices |

Whole-template checks:

| Check | Fails when |
|---|---|
| Required fields | A field the classification requires has no fixed value, no required parameter and no component default |
| Overridable | An `overridable` path is not set in `fields`, or is `baseConfiguration.build.buildSystem` |
| Own rules | A fixed value breaks one of the template's rules |
| Maven qualifier | `baseConfiguration.mavenArtifacts[0].extension` or `.classifier` is set, but `.groupPattern` or `.artifactPattern` is not |
| VCS entries | A field of `baseConfiguration.vcsEntries[n]` with `n` above 0 is set, and the indexes set do not run from 0 without a gap (one problem, naming the first missing entry), or an entry set has no `vcsPath`, or one after the first no `checkoutDirectory`, filled as a required field is |
| Build working directory | `baseConfiguration.vcsEntries[0].checkoutDirectory` is set, and `baseConfiguration.buildWorkingDirectory` is not filled as a required field is |

Required fields, by classification:

| Classification | Required |
|---|---|
| Any | `name`, `componentOwner`, build system, Jira project key, full version format |
| Any, unless the build system needs no VCS | The first VCS entry's path, branch and tag |
| Explicit and external | `displayName`, `releaseManager`, `securityChampion` |
| Explicit and external, unless the build system is `WHISKEY` | At least one of: Maven GAV (group and artifact pattern), Docker image name, package name |

- The build systems that need no VCS are `PROVIDED`, `ESCROW_PROVIDED_MANUALLY`,
  `ESCROW_NOT_SUPPORTED`, `WHISKEY` and `BS2_0`. A build system taken from a parameter SHALL count
  as needing VCS and as not `WHISKEY`. A build system the template leaves unset SHALL be the
  `component-defaults` one; a default `BS2_0` is ignored.
- A field fills a requirement when it has non-blank literal text, alone or around a parameter, or a
  fixed list item, uses a required parameter, or gets a value from `component-defaults`. A `title`
  or `kebab` expression is the one exception this load check cannot see: a required parameter
  guarantees a non-blank value, not a non-blank render, since an all-separator value renders empty
  under either filter.
- A template rule on a field the template leaves unset, or fixes blank (which R2 leaves unset), is
  checked against the default R7 would give it, or against an empty value. A build system fixed
  blank is the `component-defaults` one, as when it is unset.
- Copyright SHALL NOT be checked on load; the dry run's create step checks it.

Not checked on load, because they depend on data that changes at runtime:

- Fixed labels; the dry run checks them against the labels dictionary.
- A `labels` parameter's default; P7 checks it at the dry run, when the default is used.
- Fixed people; the dry run's create step checks them, as on any create.
- A `person` parameter's default; P8 checks it at the dry run, when the default is used.
- Uniqueness, such as a fixed name already taken; the dry run's create step checks it.
- A field whose only content is a `title` or `kebab` expression, when the parameter's actual value
  renders it empty (such as a value made entirely of separators): R2 leaves the field unset, as for
  any other empty render. A field `component-defaults` also covers then takes that default, as R7
  gives any other field R2 leaves unset. One that is required, that no default covers, and that
  today's create itself requires, reaches the create step still missing, and the problem names the
  parameters the field is built from — a `pattern` on the parameter is how a template author rules
  this out.

#### Scenario: Key not for the type
- **WHEN** a `text` parameter has `options`
- **THEN** the template is failed with a problem naming the parameter and `options`

#### Scenario: Fixed person not checked on load
- **WHEN** a template fixes `componentOwner` to a login the employee service reports as inactive
- **THEN** the template is live, and the dry run reports the inactive owner as a template problem

#### Scenario: Unused parameter
- **WHEN** a template defines `PLUGIN` and no field uses it
- **THEN** the template is failed with a problem naming `PLUGIN`

#### Scenario: Person in free text
- **WHEN** `displayName` is `"{{ OWNER }} tools"` and `OWNER` is a `person` parameter
- **THEN** the template is failed with a problem naming `displayName` and `OWNER`

#### Scenario: Unknown filter
- **WHEN** a field uses `{{ CLIENT_CODE | capitalize }}`
- **THEN** the template is failed with a problem naming the field

#### Scenario: Required field missing
- **WHEN** an explicit, external template sets no `displayName`, has no required parameter for it,
  and `component-defaults` has no display name
- **THEN** the template is failed with a problem naming `displayName`

#### Scenario: Distribution missing
- **WHEN** an explicit, external template with build system `GRADLE` sets no Maven GAV, Docker
  image or package name
- **THEN** the template is failed with a problem naming the distribution fields

#### Scenario: Maven extension without a GAV
- **WHEN** a template sets `baseConfiguration.mavenArtifacts[0].extension: tgz` and no
  `baseConfiguration.mavenArtifacts[0].groupPattern`
- **THEN** the template is failed with a problem naming
  `baseConfiguration.mavenArtifacts[0].extension`

#### Scenario: Second VCS entry without a checkout directory
- **WHEN** a template sets `baseConfiguration.vcsEntries[1].vcsPath` and no
  `baseConfiguration.vcsEntries[1].checkoutDirectory`
- **THEN** the template is failed with a problem naming
  `baseConfiguration.vcsEntries[1].checkoutDirectory`

#### Scenario: Gap in the VCS entries
- **WHEN** a template sets `baseConfiguration.vcsEntries[0]` and `baseConfiguration.vcsEntries[2]`
  and nothing of `baseConfiguration.vcsEntries[1]`
- **THEN** the template is failed with one problem naming `baseConfiguration.vcsEntries[1]`

#### Scenario: VCS entry index too large
- **WHEN** a template sets `baseConfiguration.vcsEntries[99999999999].vcsPath`
- **THEN** the template is failed with a problem naming that key: the list index is too large

#### Scenario: Source path of a VCS entry
- **WHEN** a template sets `baseConfiguration.vcsEntries[1].sourcePath: services/{{ UI | kebab }}`
- **THEN** the template loads, `sourcePath` is not required on any entry, and the rendered value is
  the Source Path of the second VCS entry of the created component

#### Scenario: Invalid source path
- **WHEN** a dry run renders a `sourcePath` that breaks the Source Path rules of ADR-022 (for
  example `../x`)
- **THEN** the dry run reports a problem on that entry's `sourcePath` naming the parameters it is
  built from, and nothing is created

#### Scenario: Every VCS entry in a checkout directory
- **WHEN** a template sets `baseConfiguration.vcsEntries[0].checkoutDirectory` and no
  `baseConfiguration.buildWorkingDirectory`
- **THEN** the template is failed with a problem naming `baseConfiguration.buildWorkingDirectory`

#### Scenario: Default not set either
- **WHEN** a template sets no VCS branch for a build system that needs VCS, and
  `component-defaults` has no `vcs.branch`
- **THEN** the template is failed with a problem naming `baseConfiguration.vcsEntries[0].branch`;
  no fallback such as `master` is applied

#### Scenario: No VCS for a build system that needs none
- **WHEN** a template fixes `baseConfiguration.build.buildSystem: PROVIDED` and sets no VCS path
- **THEN** the template is live

#### Scenario: Overridable path not set
- **WHEN** `overridable` lists `baseConfiguration.jira.projectKey` and `fields` does not set it
- **THEN** the template is failed with a problem naming that path

#### Scenario: Build system not overridable
- **WHEN** `overridable` lists `baseConfiguration.build.buildSystem`
- **THEN** the template is failed with a problem naming that entry: the build system decides on
  load which VCS fields are required and defaulted, and a `crs-list` parameter of `build-systems`
  lets the creator choose it instead

#### Scenario: Broken template next to working ones
- **WHEN** a reload adds a broken template next to a live one
- **THEN** the reload is applied, the broken one is failed with its problems, and the live one
  stays offered

### Requirement: Describe a template's parameters

`GET /rest/api/4/component-templates/{id}` SHALL return a live template to a user with
`ACCESS_COMPONENTS`:

- its id, version, title, description, classification and overridable paths;
- every parameter, in configured order, with its name, label, hint, type, whether it is
  required, its type's settings and its default.

A failed or unknown template SHALL return 404.

#### Scenario: Text parameter
- **WHEN** a `text` parameter has a pattern, message and maximum length
- **THEN** all three are returned with its default

#### Scenario: CRS list parameter
- **WHEN** a parameter is `crs-list` with `list: labels`
- **THEN** it returns the labels list's current values and that several values are allowed

#### Scenario: Current user default
- **WHEN** a `person` parameter defaults to `current-user` and `jdoe` asks
- **THEN** its default is returned as `jdoe`

#### Scenario: Failed template
- **WHEN** the template is failed
- **THEN** the response is 404

### Requirement: Parameter values are checked

The registry SHALL check submitted values against the template's parameters. Every failure SHALL
be reported against its parameter, with a message a creator can act on.

| Check | Applies to | Fails when |
|---|---|---|
| P1 Known parameter | All | A value is given for a parameter the template does not define |
| P2 Required | All | A required parameter is missing or empty |
| P3 Number of values | All | Several values are given for a single-value parameter |
| P4 Maximum length | `text` | The value is longer than `max-length` |
| P5 Pattern | `text` | The value does not match `pattern`; the message is the template's `message` when set |
| P6 Option | `select` | A value is not one of the options |
| P7 List value | `crs-list` | A value is not in its list at the time of the check |
| P8 Active employee | `person` | A login is not an active employee |
| P9 Maximum selection | `select` | More options are selected than `max-selection` |

How values are taken:

- Blank values SHALL be dropped, and a value given twice SHALL count once, for any parameter: a
  single-value parameter given the same value twice passes P3.
- A parameter absent, empty, or given only blank values SHALL take its default.
- An empty optional parameter without a default SHALL pass and add nothing.
- When the employee service cannot be reached or is not configured, P8 SHALL pass, as on create.
  A login the service does not know SHALL fail P8, as an inactive one does.

#### Scenario: Pattern with the template's message
- **WHEN** `PLUGIN_CODE` is `core` against `^[A-Z][A-Z0-9]{2,15}$` with the message
  "3–16 upper-case letters or digits, starting with a letter."
- **THEN** the failure names `PLUGIN_CODE` with that message

#### Scenario: Client code not among the options
- **WHEN** `CLIENT_CODE` is a `select` with options `ACME` and `GLOBEX`, and the value is `XYZ`
- **THEN** P6 fails naming `CLIENT_CODE`

#### Scenario: Label not in the dictionary
- **WHEN** a `labels` parameter is given `nosuchlabel`, which is not in the labels dictionary
- **THEN** P7 fails naming the parameter

#### Scenario: Several failures
- **WHEN** one parameter is missing and another breaks its pattern
- **THEN** both failures are reported

#### Scenario: Inactive person
- **WHEN** `COMPONENT_OWNER` is a login the employee service reports as inactive
- **THEN** P8 fails naming `COMPONENT_OWNER`

### Requirement: Rendering

The registry SHALL turn a template, values that passed the checks, and optional overrides into a
create request. The same input SHALL always give the same request. For each field it sets, the
registry SHALL record the parameters the value came from.

| Rule | What happens |
|---|---|
| R1 Free text | Each expression is replaced by the parameter's value, converted by `lower`, `upper`, `title` or `kebab`; the text around it is kept |
| R2 Empty values | An empty optional parameter is replaced by nothing; a field that ends up empty is unset |
| R3 Whole values | A CRS value or Person field set to `{{ NAME }}` takes the value as it is |
| R4 Free-text lists | Each item follows R1 and R2; an empty item is dropped; a multi-value parameter becomes one item per value |
| R5 CRS and people lists | The items in the order the template lists them, a parameter's values in its place, without duplicates |
| R6 Classification | Always the template's |
| R7 Defaults | A field still unset takes its non-blank value from `component-defaults` (see below) |
| R8 Overrides | An override replaces the rendered value of its field, and nothing else |

R7 SHALL apply only to the fields the Portal's create wizard pre-fills from `component-defaults`:

- build system;
- display name;
- copyright, only for an explicit, external template;
- Jira project key;
- the full, line, minor, release and build version formats;
- escrow generation;
- the first VCS entry's tag and branch, only when the build system needs VCS.

The VCS entries SHALL be built for every index up to the last one any field sets, in index order,
counting an entry after the first that renders empty, so it keeps its place. A lone first entry
that renders empty SHALL be left out.

Two defaults apply, one after the other, and neither stands in for the other:

- A parameter's default comes from the template's `default` key, and only from there. It fills an
  absent or blank parameter before rendering.
- A field's default comes from `component-defaults`, and only for the fields above. R7 fills a field
  that is still unset after rendering, including one R2 left unset because it rendered empty. A
  field that renders a value, even one shorter than intended because an optional parameter was
  empty, keeps it and does not take a default.

`component-defaults` is the same source the Portal's create wizard pre-fills from. The wizard shows
those values to the user, who sends a full request, and the registry adds nothing to it. A template
asks only for its parameters, so the registry applies them instead, with the same result.

#### Scenario: Case conversion around fixed text
- **WHEN** `name` is `"{{ CLIENT_CODE | lower }}-plugin-{{ PLUGIN_CODE | lower }}"` with `ACME`
  and `CORE`
- **THEN** `name` is `acme-plugin-core`, from `CLIENT_CODE` and `PLUGIN_CODE`

#### Scenario: Empty optional parameter
- **WHEN** an optional `SUFFIX` is empty in `"{{ CLIENT_CODE | lower }}-plugin{{ SUFFIX }}"`
- **THEN** the value is `acme-plugin`

#### Scenario: Title case
- **WHEN** `displayName` is `"{{ PLUGIN_NAME | title }}"` with `payment-methods`
- **THEN** `displayName` is `Payment Methods`

#### Scenario: Kebab case
- **WHEN** `displayName` is `"{{ PLUGIN_NAME | kebab }}"` with `Payment Methods`
- **THEN** `displayName` is `payment-methods`

#### Scenario: Title or kebab collapses to empty
- **WHEN** `displayName` is `"{{ PLUGIN_NAME | kebab }}"` and `PLUGIN_NAME` is `"---"`
- **THEN** `displayName` is unset, as R2 leaves any other empty render

#### Scenario: Labels combine
- **WHEN** the template fixes `labels: [plugin]` and adds `{{ EXTRA }}` with `plugin` and `ui`
- **THEN** `labels` is `plugin`, `ui`

#### Scenario: Default for an unset field
- **WHEN** the template sets no `baseConfiguration.jira.versionFormat` and `component-defaults`
  has one
- **THEN** the rendered request carries the default, with no source parameter

### Requirement: One endpoint, dry run by default

`POST /rest/api/4/component-templates/{id}/components` SHALL take parameter values, overrides, a
Jira task key and a comment, and a `dryRun` query parameter:

| `dryRun` | What happens |
|---|---|
| Absent or `true` | A dry run: nothing is created |
| `false` | A create from the template |

- A dry run and a create SHALL take the same body and run the same steps; only a create commits.
- Both SHALL require a user the availability rule lets use the template (`CREATE_COMPONENTS` in
  this change), and answer 403 otherwise.
- A malformed Jira task key SHALL be rejected with 400 on both, so a dry run finds it before the
  create.
- A failed, removed or unknown template SHALL answer 404 on both.
- When several of these fail, the first in this order SHALL answer:

  | Order | Check | Status |
  |---|---|---|
  | 1 | Jira task key pattern | 400 |
  | 2 | User has `ACCESS_COMPONENTS` | 403 |
  | 3 | Template live | 404 |
  | 4 | User may use the template | 403 |
  | 5 | User may override, when the request has overrides | 403 |
  | 6 | Every override path is overridable | 400 |

  Only then do the dry-run steps run.

#### Scenario: Order of the checks
- **WHEN** a request with a malformed Jira task key names an unknown template
- **THEN** the response is 400

#### Scenario: No dryRun means a dry run
- **WHEN** a request without `dryRun` passes every check
- **THEN** the response is 200 with a valid result, and nothing is created

#### Scenario: User who may not create components
- **WHEN** a user without `CREATE_COMPONENTS` sends a dry run
- **THEN** the response is 403

#### Scenario: Same body, dry run then create
- **WHEN** a request passes with `dryRun` absent, and the same body is sent with `dryRun=false`
- **THEN** the second response is 201 with the component, unless something changed in between

### Requirement: Dry run

A dry run SHALL run these steps:

1. Check the parameter values. When any check fails, stop here.
2. Render the template.
3. Check the template's field rules on the rendered request, a VCS entry whose `vcsPath` rendered
   empty, its fixed labels, and the override values.
4. Run today's create on the rendered request, in a transaction that is always rolled back.

It SHALL return:

- whether the input is valid;
- every parameter problem;
- the rendered request, and each set field's source parameters;
- the paths an override set, whose source parameters are empty;
- every problem found after rendering.

How problems are reported:

- A problem on a field SHALL name the field and its source parameters; for a field that rendered
  empty, the parameters it is built from.
- A problem on a field the template fixes, fills from `component-defaults` or leaves unset SHALL be
  marked a template problem; a problem on an overridden field SHALL NOT.
- A fixed label not in the labels dictionary SHALL be reported as a template problem.
- Today's create stops at its first failure, so at most one problem SHALL come from step 4,
  worded as the create words it.
- A `sourcePath` failure of the create SHALL be a problem on that entry's `sourcePath`; one that is
  an entry repeating an earlier entry's repository and Source Path SHALL also name that entry's
  `vcsPath`, and only its `vcsPath` when the template sets no `sourcePath`.
- A unique-index violation from a concurrent create SHALL be a problem on `name`, saying another
  component took the key or display name at the same moment.
- Any other database constraint failure, such as a value too long for its column, SHALL be a
  problem on no field, worded as today's create words it, and SHALL NOT say to run again.

It SHALL answer 200 whether or not the input is valid. Nothing SHALL be created, saved or
recorded in the audit.

#### Scenario: Parameter problems stop the dry run
- **WHEN** any parameter check fails
- **THEN** the result lists the parameter problems, carries no rendered request, and is not valid

#### Scenario: Key taken
- **WHEN** the rendered `name` is the key of an existing component
- **THEN** the result has a problem on `name` naming `CLIENT_CODE` and `PLUGIN_CODE`, and nothing
  is created

#### Scenario: Field rule
- **WHEN** a template rule on `name` fails for a key built from `PLUGIN_CODE`
- **THEN** the problem carries the rule's message and names `PLUGIN_CODE`

#### Scenario: Rules and the create step both reported
- **WHEN** a field rule fails and today's create would also fail on another field
- **THEN** both problems are reported

#### Scenario: Nothing written
- **WHEN** a dry run passes
- **THEN** no component, label, audit row or other record exists afterwards

#### Scenario: Unknown label in the template
- **WHEN** the template fixes a label that is not in the labels dictionary
- **THEN** the dry run reports a template problem on `labels`

#### Scenario: VCS entry rendered empty
- **WHEN** the second VCS entry's `vcsPath` and `checkoutDirectory` are `{{ UI | kebab }}` and `UI`
  is `---`
- **THEN** the dry run reports a problem on `baseConfiguration.vcsEntries[1].vcsPath` naming `UI`,
  not a template problem, and a create answers 422

#### Scenario: Failed template
- **WHEN** the template is failed or unknown
- **THEN** the response is 404

### Requirement: Create from a template

`POST /rest/api/4/component-templates/{id}/components?dryRun=false` SHALL:

- run the dry-run steps at that moment;
- create the component only when no problem is found, with the audit entry any create writes;
- when a problem is found, answer 422 with the dry-run result and create nothing;
- answer 404 when the template is failed, removed or unknown at that moment.

The Jira task key and comment SHALL follow today's create:

- a key that does not match today's pattern SHALL be rejected with 400;
- a blank or absent key SHALL be accepted.

The component SHALL record the template as its origin, as the `component-origin` capability
(`record-component-origin` change) specifies.

#### Scenario: Created
- **WHEN** every check passes
- **THEN** the response is 201 with the component, and the audit row carries the Jira task key
  and comment

#### Scenario: Problem found
- **WHEN** the dry-run steps find a problem
- **THEN** the response is 422 with the same body a dry run returns, and nothing is created

#### Scenario: Malformed Jira task key
- **WHEN** the request's Jira task key is `not a key`
- **THEN** the response is 400 and nothing is created

#### Scenario: No Jira task key
- **WHEN** the request has no Jira task key and every check passes
- **THEN** the component is created, as any create without a key is

#### Scenario: Template removed meanwhile
- **WHEN** the template was removed by a reload after the creator's dry run, and the create is sent
- **THEN** the response is 404

### Requirement: Overrides

The registry SHALL accept an override only when:

- its path is in the template's `overridable`; and
- the availability rule lets the user override.

An accepted override SHALL still pass every check. An override of a field a parameter could
fill SHALL be checked as that parameter would be: a CRS value or `labels` item SHALL be in its
registry list, a `componentOwner`, `releaseManager` or `securityChampion` login SHALL be an
active employee, and a field that is not a list SHALL take one value. In this change, every user
who may use the template may override.

#### Scenario: Overridable field
- **WHEN** a user overrides `baseConfiguration.vcsEntries[0].vcsPath`, which is overridable
- **THEN** the component is created with that value

#### Scenario: Field not overridable
- **WHEN** a request overrides `name`, which is not overridable
- **THEN** the response is 400 naming `name`, and nothing is created

#### Scenario: Override not allowed for the user
- **WHEN** the availability rule says the user may not override (not reachable in this change)
- **THEN** the response is 403, and nothing is created

#### Scenario: Invalid override
- **WHEN** an override makes the component fail a check
- **THEN** the problem is reported on the overridden field

#### Scenario: Label override not in the dictionary
- **WHEN** `labels` is overridable and a request overrides it with a label not in the dictionary
- **THEN** the problem is on `labels`, not a template problem; a create answers 422 and the label
  is not added to the dictionary

### Requirement: Administrator read

`GET /rest/api/4/admin/component-profiles` SHALL return to an administrator:

- every configured profile and template, live or failed, each with:
  - its status and every problem;
  - its definition, when live;
  - its configuration as read, dumped back to YAML under its id;
- the configuration version in use, when the config server reports one;
- the outcome of the last load or reload, with its problems when it failed.

#### Scenario: Failed template listed
- **WHEN** an administrator asks and a template is failed
- **THEN** it is included with its problems and its configuration text

#### Scenario: Last reload failed
- **WHEN** the last reload failed on an invalid regular profile
- **THEN** the result says so with the problems, and lists the entries still in use with the
  configuration version they were loaded from, not the one the failed reload read

#### Scenario: Not an administrator
- **WHEN** a user without `IMPORT_DATA` asks
- **THEN** the response is 403
