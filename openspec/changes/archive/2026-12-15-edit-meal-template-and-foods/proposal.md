# Proposal

## Why

The plan is currently read-only and seeded from a fixed workbook, so users cannot adjust portions or choose their own foods. A reusable portion template plus per-day food selection lets each person adapt the SMAE-based plan to their needs while keeping calculations and the shopping list accurate.

## What Changes

- Add a meal template that defines portions (decimal, minimum 0) per food group for each of the 5 meals; the template applies to all days.
- Allow editing template portions; when a template portion changes, that meal+group slot updates across all days while preserving each day's selected concrete food.
- Allow selecting a concrete food per day for each meal+group slot, limited to the SMAE catalog items of that group (or leaving it as an unnamed equivalent).
- Keep all group rows present in each meal even when the template portion is 0.
- Recalculate slot quantity, macros, meal/day totals, and the shopping list from the edited portions/foods.
- Persist template portions and per-day food selections locally on the device (offline); no backend.

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `meal-plan-view`: allow editing the meal template portions (per group per meal, applied to all days) and selecting a concrete food per day per slot from the group's SMAE catalog, with local persistence and recalculated totals.

## Impact

- Data: persist user-edited template portions and per-day food selections (local store/DB); seed/migration must preserve existing user edits.
- Domain: calculations already use `portions` and `food_item` per slot; ensure 0-portion rows remain and contribute zero.
- UI: day/meal view gains controls to pick a food (filtered by group) and to edit template portions (applies to all days); week/shopping views reflect updated values.
- No new dependencies, no backend; SMAE catalog and macro formulas unchanged.
