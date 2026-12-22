# Tasks

## 1. Seed and data model (7 days)

- [x] 1.1 Extend seed generation so the plan includes Saturday (dayIndex 6) and Sunday (dayIndex 7) with the same 5 meals × 9 food-group slot structure, `foodItemId = null` and `portions = 0.0`; regenerate `app/src/main/assets/seed.json` and verify it contains 7 days (35 day-meals) and the Sat/Sun slots are empty (null food, 0 portions).
- [x] 1.2 Update `SeedImporter` to idempotently ensure day 6 and 7 slots exist on startup (insert the empty Sat/Sun grid only when those day indexes are missing, without deleting/rewriting existing plan rows) and add/adjust a unit test that verifies an existing 5-day DB gains Sat/Sun empty slots while preserving existing plan rows, personas, and checks.

## 2. Domain and settings

- [x] 2.1 Update `calcWeek` to compute Monday–Sunday (days 1–7) and add/adjust a unit test that verifies 7 `DayCalc` entries are returned in order and a day with only empty (0-portion, null-food) slots totals 0 macros.
- [x] 2.2 Add persisted per-day "included in plan" setting in `SettingsRepository` (DataStore, default all days 1–7 included) with a read/write API, and add a unit test that verifies the default is all 7 days and a changed selection persists.

## 3. UI

- [x] 3.1 Update the Week screen to show 7 days (Mon–Sun) with a per-day include checkbox bound to the persisted setting, keeping excluded days visible but visually de-emphasized and still navigable; add Sábado/Domingo string resources and `dayName`/`dayShort` mappings and verify the screen renders 7 days.
- [x] 3.2 Update the Shopping screen to offer 7 day chips and default the selected days to the included-days setting (falling back to all 7) while keeping manual toggles session-local; verify the default selection matches the included-days setting and aggregation still sums only selected days.

## 4. Verification

- [x] 4.1 Run `./gradlew test` and `./gradlew assembleDebug` and verify both succeed; then on emulator/device confirm the 7-day week renders, Sat/Sun are empty, inclusion toggles persist across restart, and shopping defaults to included days.
