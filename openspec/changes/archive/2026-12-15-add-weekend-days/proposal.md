# Proposal

## Why

The weekly plan currently covers only Monday–Friday, but the user needs to plan and shop for the full week. Adding Saturday and Sunday (with the ability to include or exclude each day) makes the plan match real weekly routines without forcing weekend days into every calculation.

## What Changes

- Extend the weekly meal plan from Monday–Friday (5 days) to Monday–Sunday (7 days), keeping the same structure (5 meals per day: Desayuno, Almuerzo, Comida, Colación, Cena).
- Seed Saturday and Sunday as empty days by default (same slot structure, no named food, portions/macros totaling 0) because the source workbook only provides Monday–Friday; the app remains read-only.
- Add a per-day "include in plan" checkbox (persisted locally) so each day can be considered part of the plan or not. Default: all 7 days included.
- Week view shows all 7 days and reflects each day's included/not-included state (non-included days remain visible but de-emphasized).
- Shopping list defaults its day selection to the days marked as included (user can still adjust the selection) and aggregates/scales only selected days as before.

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `meal-plan-view`: expand the plan from Mon–Fri to Mon–Sun (Sat/Sun empty by default) and add a per-day "include in plan" toggle that is persisted and reflected in the week view.
- `shopping-list`: default the shopping-list day selection to the days currently marked as included in the plan (while keeping manual day selection).

## Impact

- Seed data/assets: `app/src/main/assets/seed.json` and/or seed extraction to represent 7 days (Sat/Sun empty slots).
- Domain: `domain/Calculations.kt` week calculation currently hardcodes days 1–5.
- Data/persistence: store per-day included state locally (e.g., DataStore) alongside existing settings (`personas`); seed/import logic must not overwrite user day-inclusion settings.
- UI: `WeekScreen` (show 7 days + include checkbox/state), `DayScreen`/`dayName`/strings for Sábado & Domingo, `ShoppingScreen` (7 day chips + default selection from included days), navigation labels as needed.
- Tests: update/add unit tests for 7-day calculation and for included-day default selection behavior; re-run `./gradlew test`.
- No new dependencies, no backend, no change to SMAE catalog or macro/quantity formulas.
