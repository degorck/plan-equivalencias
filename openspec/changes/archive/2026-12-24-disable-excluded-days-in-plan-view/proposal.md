# Proposal

## Why

In "Ver plan" every day can currently be opened, including days the user unchecked in the weekly plan, so the read-only view presents days that are not part of the plan as if they were planned. The user wants those days disabled in the plan view selector instead.

## What Changes

- In the "Ver plan" day selector, days marked as not included in the weekly plan ("Incluir" unchecked) become **disabled**: their day chips stay visible but cannot be selected, so their prepared foods cannot be opened from this view.
- The initially shown day becomes the **first included day** (Monday when Monday is included), instead of always Monday.
- If no day is included, all chips are disabled and the content area shows a message stating that no days are included in the plan, instead of a day's foods or the empty-day message.
- Included days keep current behavior, including showing the existing empty-state message when an included day has no selected foods.
- This reverses the earlier assumption in `add-plan-view` that every day remains selectable in the plan view regardless of inclusion. The weekly plan toggle itself, the day detail, and the shopping list are unchanged.

Assumptions recorded for this proposal:

- "Not planned" means the per-day inclusion setting controlled by "Incluir" in the weekly plan, not a day that merely has no selected foods.
- Excluded days remain visible as disabled chips (rather than being removed from the selector) so the user can see which days exist and why they cannot be opened.

## Capabilities

### New Capabilities

- None.

### Modified Capabilities

- `meal-plan-view`: the plan view day selector respects per-day inclusion — excluded days are disabled and unselectable, the view starts on the first included day, and a no-included-days state is shown when none are included.

## Impact

- `PlanViewScreen.kt`: receives `includedDays`, disables chips for excluded days, derives the effective selected day from the included set, and shows a distinct no-included-days message when the set is empty.
- `MainActivity.kt`: passes the already-collected `includedDays` state to `PlanViewScreen`, like it already does for the weekly and shopping screens.
- `strings.xml`: one new es-MX message for the no-included-days state.
- `PlanViewScreenTest.kt`: existing fixtures gain an included-days argument; new tests cover disabled chips, first-included default day, and the no-included-days state.
- No ViewModel, domain, database, backup, catalog, or shopping-list changes.
- Sequencing: `add-plan-view` is complete but not yet archived, and its delta is what introduces the "Day selection inside the plan view" requirement this change modifies. Archive `add-plan-view` first so this change's MODIFIED requirement applies against the main spec text that archive creates.
