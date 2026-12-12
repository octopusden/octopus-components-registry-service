## Purpose

Defines the consistency contract between what the v4 editor writes and shows and what CRS resolves for v1–v3 consumers and the as-code view.

## ADDED Requirements

### Requirement: The hotfix version format has one effective storage

`jira.hotfixVersionFormat` SHALL be read from the BASE configuration row and per-range override rows only. A v4 edit of the component's hotfix version format SHALL write the BASE row.

The scenarios apply to components whose effective source is the database, at supported versions with a Jira project key.

#### Scenario: Editing the hotfix version format changes what builds resolve

- **GIVEN** a component imported with a non-null hotfix version format on its BASE row
- **WHEN** its hotfix version format is updated through v4
- **THEN** the v1–v3 Jira component for any version outside a hotfix override range returns the updated format
- **AND** `detailed-version` computes `hotfixVersion` with the updated format where the version is hotfix-eligible

#### Scenario: A range override still wins over BASE

- **WHEN** a hotfix version format override exists for a range
- **THEN** versions inside the range resolve the override, and versions outside it resolve the BASE value

#### Scenario: Erasing the format clears it

- **WHEN** the BASE hotfix version format is set to an empty or whitespace value through v4 create or update
- **THEN** BASE holds no hotfix version format

#### Scenario: Null or omitted leaves the format unchanged

- **WHEN** a v4 update sends `null` for the BASE hotfix version format, or omits it
- **THEN** the stored format is unchanged

#### Scenario: Diverged data resolves to the value the editor showed

- **GIVEN** a component whose component-level and BASE hotfix version formats are both non-null and differ, compared as stored
- **AND** the audit log has a v4 update of the component-level format to that value
- **WHEN** the reconciliation migration runs
- **THEN** the BASE row holds the component-level value and the migration log lists the component

#### Scenario: An unexplained difference keeps what builds resolve

- **GIVEN** a component whose component-level and BASE hotfix version formats are both non-null and differ, with no v4 update to that value in the audit log
- **WHEN** the reconciliation migration runs
- **THEN** the BASE row is unchanged, the component-level value is cleared, and resolved output does not change

#### Scenario: A component-only value moves to BASE

- **GIVEN** a component with a non-null component-level hotfix version format and a null BASE value
- **WHEN** the reconciliation migration runs
- **THEN** the BASE row holds the component-level value and the resolved output does not change

#### Scenario: A null component value keeps BASE

- **GIVEN** a component whose component-level hotfix version format is null
- **WHEN** the reconciliation migration runs
- **THEN** the BASE row value is unchanged

#### Scenario: A component without a BASE row and without a value is left as it is

- **GIVEN** a component with no BASE row and a null component-level hotfix version format
- **WHEN** the reconciliation migration runs
- **THEN** nothing is written for it and it is counted in the migration log

#### Scenario: A component without a BASE row but with a value stops the migration

- **GIVEN** a component with no BASE row and a non-null component-level hotfix version format
- **WHEN** the reconciliation migration or the startup callback runs
- **THEN** it fails and names the component

#### Scenario: Writes made during a rollback survive the return

- **GIVEN** the reconciliation migration has run and the previous binary then wrote a component-level hotfix version format
- **WHEN** the new binary starts again
- **THEN** the BASE row holds the value the previous binary wrote, and the component-level value is null

#### Scenario: Rolling back needs no restore

- **GIVEN** the reconciliation migration has run
- **WHEN** the previous binary starts against the database
- **THEN** it resolves the same hotfix version formats as the new binary, including for a format cleared after the migration

#### Scenario: A Git-routed component is unaffected

- **GIVEN** a component whose effective source is Git
- **THEN** its v1–v3 output for named reads does not change

### Requirement: Every v4-writable configuration path is classified, and the named scenarios are read back

Every configuration path writable through the v4 component and override write paths SHALL be classified in the consistency guard, and every unclassified field of the v4 write request types SHALL fail the build. The named write→read scenarios SHALL write through v4 and read each reader they check over HTTP after a fresh persistence context. A failing scenario/step × reader cell SHALL be listed as a known gap with a TD reference.

#### Scenario: An unclassified writable path fails the build

- **WHEN** a property is added to a v4 write request type or to the configuration row accessors and the classification does not cover it
- **THEN** the consistency test fails

#### Scenario: A fixed known gap must be removed

- **WHEN** a known-gap entry starts passing
- **THEN** the test fails until the entry is removed

#### Scenario: A known gap needs a TD

- **WHEN** a known-gap entry has no matching `TD-NNN` file
- **THEN** the test fails
