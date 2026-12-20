## Decisions

### 1. Labels options are checked by the dry run, not on load

- Options of `build-systems` and `escrow-generation` are checked on load against the enums, as
  `default` is today.
- Options of `labels` are checked by every dry run and create, against the dictionary at that
  moment, and reported as a template problem — the same rule as fixed labels
  (`add-component-templates`, Decision 4).
- Why not on load:
  - the dictionary is database rows; the catalog loads without the database (`no-db` mode too);
  - a label missing from one environment's dictionary would fail a correct template, and adding
    the label would not bring it back until the next reload.
- Accepted: a typo in a labels option is found by the first dry run, not by the reload.

### 2. A chosen option missing from the dictionary is the template's problem

- The parameter checks stop the run on failure, before the template checks. P7 would report a
  chosen `helm` missing from the dictionary as the user's mistake.
- So P7 skips a value that is one of the parameter's options; the template check reports it.
- A value outside the options gets P6 only, not P7 as well.

### 3. The API returns the options unfiltered

- `values` holds the options in configured order, not filtered by the dictionary: a missing label
  fails the dry run with a clear problem instead of silently leaving the form.
- `options` stays absent for `crs-list`; the Portal reads `values` either way.

## Risks

- "Exactly one" needs `required` (default `true`) as well as `max-selection: 1`; with
  `required: false`, no label passes.
- A `labels` override bypasses the options. The solution template should not list `labels` as
  overridable.
