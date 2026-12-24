# Proposal

## Why

The only way to see the prepared plan is through the editable screens: the weekly plan lists days and macro totals, and the day detail mixes each selected food with equivalent-only placeholders, zero-portion rows, and tap-to-edit affordances. There is no calm, read-only place to simply check what was prepared after editing the plan.

## What Changes

- Add a new **"Ver plan"** destination to the bottom navigation bar, alongside Plan, Compras, and Acerca de. It is a top-level tab, not a button inside the editable screens.
- The new view shows one day at a time, selected with an in-view day selector (Monday–Sunday), laid out very similarly to the current day detail screen ("plan" day view): day totals card, a card per meal with its macro row, food-group headers, and one row per food with portions, quantity + unit, and kcal.
- Unlike the day detail, **only rows for selected foods with effective portions > 0 are shown**. Equivalent-only placeholders (including unassigned remainders), zero-portion rows, disabled groups contributing zero, and group/meal headings with no visible food rows are omitted.
- Meal and day macro totals remain the same totals shown in the day detail (computed from the slot template portions), keeping the macros/kcal presentation equal to the day screen.
- The view is **read-only**: no row opens the food picker, and there are no checkboxes or editing controls. Changing the plan still happens in Plan / day detail / "Actualizar plan" as today, and this view reflects those edits live.
- When the selected day has no selected food with portions > 0, the view shows an explicit empty state instead of meal cards.

Assumptions recorded for this proposal (chosen to keep scope small):

- The day selector lives inside the view; the selected day starts at Monday when the view is opened, is kept only in memory for the session, and is not persisted.
- All seven days are selectable in this view regardless of the per-day "Incluir" setting, which continues to govern the weekly plan and shopping list only.
- Day/meal totals are not recomputed over visible rows only; they stay equal to the day detail totals, so visible row kcals may sum to less than a meal total when an unassigned remainder is hidden.

## Capabilities

### New Capabilities

- None.

### Modified Capabilities

- `meal-plan-view`: add the read-only, filtered "Ver plan" tab that shows only selected foods with portions > 0 for the selected day, with the same macro presentation as the day detail and no editing affordances.

## Impact

- `MainActivity.kt`: new `PlanView` destination/route, a fourth bottom-navigation item, and its `NavHost` composable wired to the existing `slots`, `allocations`, and `disabledTemplateGroups` state.
- New `PlanViewScreen.kt` in the `ui` package: day selector, filtered meal/group/row rendering reusing `calcDay` results, day totals, and the empty state.
- `DayScreen.kt` / `WeekScreen.kt`: no behavior change expected; shared presentation helpers (`DayTotalsCard`, `MacroRow`, `mealLabel`, `dayName`) are reused as-is.
- `strings.xml` (es-MX): navigation label and title for the new tab, day-selector semantics if needed, and the empty-day message.
- Tests: new instrumented tests for the filtered read-only rendering (visible selected foods, hidden equivalents/zero rows, empty day, non-tappable rows), following the existing `DayScreenTest` patterns.
- No database schema, data model, domain calculation, catalog, shopping-list, or dependency changes.
