# Proposal

## Why

The anchored selected-foods summary below the search field (added by `show-selected-foods-under-search`) makes the current selection always visible, but its food pills are read-only: to deselect a food the user must still find and uncheck its row in the checklist. That row may be scrolled out of view or filtered out by the current search text — exactly the situations the summary exists to cover — so deselecting from the summary the user is already looking at is the natural direct action.

## What Changes

- Make each selected-food pill in the anchored summary, shown directly below the "select food" search field in the picker's selection step, clickable.
- Clicking a pill deselects that food in the current picker session: it is removed from the in-memory selection, its checklist checkbox (if visible) becomes unchecked, and the summary count and names update immediately — the same result as unchecking its checklist row.
- Deselection from a pill works even when the food is currently hidden from the checklist by the search filter or scrolled off-screen, because the summary is derived from the full selection, not the filtered list.
- Preserve existing session semantics: pill deselection writes nothing by itself (stored assignments change only on the existing Save from the Distribute step), Cancel still discards, Back/Continue still preserve session state, Continue gating is recomputed from the updated selection, and amounts already typed in the session are preserved exactly as when unchecking via the checklist.
- Keep the checklist checkboxes working as before: a deselected food can be re-selected by checking its row again, and checking/unchecking there continues to update the summary.
- Keep the summary anchored below the search field, compact, and horizontally scrollable when many names are selected; keep the explicit empty state. Scope is the selection step only — the Distribute step is unchanged.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `meal-plan-view`: add a requirement that a selected food shown in the picker's anchored summary can be clicked/tapped to deselect it within the current picker session, superseding the read-only treatment of the summary pills from `show-selected-foods-under-search`.

## Impact

- UI: `DayScreen.kt` — `SelectedFoodsSummary` (currently takes `List<String>` food names and renders non-clickable `Surface` pills) and its call site in `FoodPickerDialog`'s `PickerStep.Select`, which today passes only names derived from `selectedOptions` and discards the food ids needed to deselect. New string resource(s) in `strings.xml` likely needed for the removable-pill accessibility label (e.g. "Quitar <alimento>").
- State: reuse the existing `selectedIds` toggle already used by checklist rows; no changes to the ViewModel, repository, database, saved-allocation behavior, or search logic.
- Tests: update `DayScreenTest.kt` coverage of `SelectedFoodsSummary` for the new id/name-plus-callback shape and add click-to-deselect coverage, including a food hidden by the current search filter.
- Risk area: accidental taps on pills in the horizontally scrolling summary row, and making the pills' removability discoverable (visual affordance and accessibility semantics) without implying any action beyond deselection in the current session.
