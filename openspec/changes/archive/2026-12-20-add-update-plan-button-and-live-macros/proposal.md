# Proposal

## Why

The weekly plan screen reaches the portion template through an unlabeled pencil icon, which is hard to discover. While editing the template there is no feedback on how portion changes affect the plan's kcal and macros, so the user has to leave the screen to see the result of each edit.

## What Changes

- Replace the pencil icon action in the weekly plan with a visible, labeled **"Actualizar plan"** button that opens the portion template.
- Keep the same template destination, portion editing, disabled groups, and local persistence as today.
- Add a macro summary panel fixed at the top of the portion template showing the totals for **one day** of the plan: kcal, protein, lipids, and carbohydrates.
- Update the panel live while a valid portion value is being entered, before it is committed, so the user sees the effect as portions change. Disabled groups contribute zero, and invalid or in-progress empty input does not change the totals.
- Keep the existing SMAE equivalent formulas and display formatting; the totals are not multiplied by people or by the number of selected days.

## Capabilities

### New Capabilities

- None.

### Modified Capabilities

- `meal-plan-view`: add the labeled template entry action on the weekly plan and the live per-day macro totals feedback in the portion template.

## Impact

- `WeekScreen.kt`: top app bar action changes from an icon button to a labeled button.
- `TemplateScreen.kt`: fixed totals panel plus transient draft portion values used for the preview.
- `Calculations.kt` / `CalculationsTest.kt`: pure helper to compute the per-day template totals and tests for it.
- `strings.xml`: new `update_plan` string; the now-unused `edit_template` string can be removed.
- `MainActivity.kt`: remove the unused Edit icon import; navigation route is unchanged.
- No database schema, data model, catalog, shopping-list, or dependency changes.
