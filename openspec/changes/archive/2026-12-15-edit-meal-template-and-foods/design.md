# Design

## Context

The app is a read-only offline Android app (Kotlin/Compose/Room/DataStore) showing a Mon–Sun SMAE plan and a shopping list. Current state (see proposal for motivation):
- `meal_slot` stores per-day rows (dayIndex, meal, groupId, foodItemId nullable, portions). Seed creates 7 days × 5 meals × 9 groups = 315 slots (all groups present per meal; Sat/Sun empty). `SeedImporter` seeds plan only when empty and backfills missing weekend days without overwriting existing rows.
- Calculations: `quantity = portions * item.portionAmount` (null when no item) and macros = `portions * group macro base`; `calcWeek`/shopping aggregate over slots. 0-portion/null-food slots already compute to zero/are omitted from shopping names.
- UI: `DayScreen` renders slots read-only; `WeekScreen`/`ShoppingScreen` observe slots reactively. No edit flows exist.

## Goals / Non-Goals

**Goals:**
- Let the user define a meal template: portions (decimal, >= 0) per food group per meal, applied to all days.
- Let the user pick a concrete food per day for a meal+group slot, limited to that group’s SMAE catalog (or leave unnamed equivalent).
- Persist edits locally and keep them across restart and catalog refresh.
- Keep all 9 group rows visible per meal even when portion is 0; keep SMAE calculations unchanged.

**Non-Goals:**
- Adding/removing meals or group rows, custom groups/foods, or per-day portion overrides (template is the single source of portions).
- Backend/sync, multi-profile plans, or editing the SMAE catalog itself.
- Changing macro/quantity formulas.

## Decisions

- **Template = shared portions across days (no new table):** the template is represented by the portion value for a (meal, groupId). Editing the template updates `portions` for all `meal_slot` rows matching that meal+group across every day in one transaction, preserving each row’s `foodItemId`. Rationale: `meal_slot` already holds portions per row; a bulk update satisfies “applies to all days” with no schema migration. (Alt: separate `template_slot` table + join — more schema/migration, no benefit given per-day portion overrides are out of scope.)
- **Per-day food selection = update slot’s `foodItemId`:** selecting a food writes only that day’s slot row `foodItemId` (nullable to represent unnamed equivalent). Food choices are queried from `food_item` filtered by `groupId` (active items). Rationale: matches existing model and the “per day” rule.
- **All groups present, portion >= 0 (decimal):** enforce min 0 in UI and in DAO update; allow decimals. 0-portion rows remain stored/rendered and contribute 0 (existing calc behavior). No rows are deleted.
- **Persistence & seed safety:** edits are normal Room writes to `meal_slot`; `SeedImporter` already inserts plan only when empty and backfills only missing weekend days, never overwriting existing slot rows — so edits survive restart and catalog refresh. No importer change needed beyond existing guarantees.
- **UI surface:** add a template-portion editor (per meal, shows the 9 groups with a decimal portion control) and a per-day food picker in the day view (group-filtered SMAE list + “equivalente (sin alimento)” option). The template editor is reachable from the plan (e.g. from week/day top bar) so it’s discoverable; exact placement is an implementation detail. Reuse existing reactive flows so week/day/shopping totals refresh automatically.
- **Validation:** reject negative portions; accept decimals. Food selection is constrained to the slot’s group (query-level filter), preventing cross-group assignment.

## Risks / Trade-offs

- [Template edit overwrites per-day portion variance] → intentional: portions are global by product decision; food stays per-day.
- [Bulk update touches many rows] → small fixed set (7 days × 1 group = 7 rows per edit); trivial for Room/SQLite.
- [User sets all to 0 / leaves foods empty] → valid state (empty plan equivalent); totals show 0, shopping omits unnamed items (existing behavior).
- [Existing installs keep current portions/foods] → desired; no destructive migration.

## Migration Plan

- No Room schema migration (no new tables/columns). Deploy code; existing DB rows are edited in place.
- Rollback: reinstall/previous build; edited values remain in local DB (or cleared on uninstall).

## Open Questions

- (none — clarified: template applies to all days, per-day food only, decimals min 0, keep all group rows, persist locally.)
