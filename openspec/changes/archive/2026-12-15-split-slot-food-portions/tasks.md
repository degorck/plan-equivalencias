# Tasks

## 1. Data layer + migration (allocations)

- [x] 1.1 Add `slot_food_allocation` entity + DAO queries (allocations with food info per slot/day/all, replace-allocations transaction) and bump the DB to v2 with a real `MIGRATION_1_2` that backfills one allocation (amount = slot portions, `updatedAt = 0`) per slot with a non-null legacy `foodItemId`, leaving slot rows/settings intact; verify with a migration test that builds a v1 DB containing a named-food slot and an unnamed slot, runs the migration, and asserts the allocation row(s), preserved slot portions, and no allocation for the unnamed slot.

- [x] 1.2 Make `SeedImporter` create allocation rows for named seed slots on first seed, and add repository operations: `setSlotAllocations` (validates foods belong to the slot's group, amounts ≥ 0, sum ≤ slot template portions; replaces the slot's allocations atomically, amounts > 0 only) and template portion updates that trim allocations newest-first (`updatedAt` DESC, `id` DESC; partial reduction, delete at 0) in the same transaction — with the disable path explicitly skipping trimming; verify with unit tests covering split-save/replace, sum-over-cap and wrong-group rejection, newest-first trimming on template lowering, and allocation preservation on disable.

## 2. Domain calculations (effective allocations)

- [x] 2.1 Implement pure effective-allocation logic (disabled ⇒ all effective 0; otherwise stored amounts virtually trimmed newest-first when their sum exceeds slot portions; remainder = slot portions − Σ effective) and expand `calcDay` to allocation rows + remainder row (single equivalent row when no allocations), keeping slot macros = slot portions × group base and `calcWeek` totals unchanged; verify with `CalculationsTest` cases for a 1+1 split of 2 (quantities and macro sum), a partial remainder, disabled effective-0, transient excess virtual trimming, and zero-portion rows.

- [x] 2.2 Rework `aggregateShopping` to sum effective allocation quantities (assigned × item standard portion × personas) grouped by food + unit over selected days, excluding the equivalent remainder; verify with unit tests that split foods aggregate separately, scale by personas, and disabled allocations contribute 0.

## 3. UI - picker and day rows

- [x] 3.1 Replace the single-radio `FoodPickerDialog` with per-food decimal amount fields (seeded from current assignments, header showing assigned total vs template cap, Save enabled only when all amounts parse ≥ 0 and sum ≤ cap, Cancel discards) wired through a guarded `MainViewModel.setSlotAllocations`, and expose allocations from the ViewModel to the day screen; verify on device/emulator that assigning manzana 1 + fresa 1 within a 2-portion Fruta slot saves and persists across restart, an over-cap save is blocked, and all-zero saves clear to a fully equivalent slot.

- [x] 3.2 Render expanded day rows in `DayScreen` (one row per effective allocation with its quantity, plus an equivalent remainder row only when remainder > 0; disabled groups show preserved allocations de-emphasized at effective 0 and non-clickable); verify on device/emulator that a split slot shows both food rows with correct quantities, a partial assignment also shows the equivalent remainder row, a disabled slot's rows cannot be tapped to change assignments, and after re-enable + portions the preserved assignments contribute again up to the cap.

## 4. Verification

- [x] 4.1 Run `./gradlew test` and `./gradlew assembleDebug` (both succeed), then install `-r` over an existing install on device/emulator and verify end-to-end: the previous single-food selection became a full assignment, lowering template portions trims newest allocations first, disabling preserves allocations inactive, enabled-at-0 cannot save positive assignments, and day totals plus the shopping list reflect split assignments (remainder excluded).
