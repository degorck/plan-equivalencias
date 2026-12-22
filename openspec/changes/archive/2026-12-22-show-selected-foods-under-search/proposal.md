# Proposal

## Why

In the two-step food picker, the first step shows a searchable checklist of every food in the slot's group. After checking several foods, the checked rows become hard to track: they may be far apart in the list, filtered out by the current search text, or scrolled out of view. Users can lose count of what they have selected before continuing to distribute portions.

## What Changes

- Show an always-visible summary directly below the food search field in the picker's selection step.
- Include the live count of foods selected in the current picker session and the names of those foods, including foods preselected from existing assignments and foods checked or unchecked during the session.
- Keep the summary anchored as an extension of the search header while the checklist scrolls; it is not a row that scrolls away with the options.
- Keep it read-only: foods continue to be selected or removed through the existing checklist checkboxes, and the summary does not introduce quick-add/remove actions.
- Preserve current filtering, Continue gating, Back/session-state behavior, Cancel behavior, portion distribution, and persistence semantics. The summary reflects in-memory selection only and writes nothing by itself.
- Apply the same layout to every enabled slot's picker (not only `CEREALES`), including enabled slots whose template portions are 0. Disabled slots remain non-editable.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `meal-plan-view`: add a requirement for an anchored selected-foods count and name summary in the food picker's searchable selection step.

## Impact

- UI: `DayScreen.kt` (`FoodPickerDialog`, `PickerStep.Select` header above the checklist) and `strings.xml` for the new labels.
- State: reuse the existing `selectedIds` and `options` state in `FoodPickerDialog`; no changes to the ViewModel, repository, database, or saved allocation behavior.
- Tests: add Compose coverage through `DayScreen`/the dialog for empty, preselected, newly checked, unchecked, and filtered-search cases; no changes to pure search logic.
- Risk area: the dialog's checklist has bounded height and the keyboard can resize the dialog; the summary must stay compact and avoid hiding the options list.
