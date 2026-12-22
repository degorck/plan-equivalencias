# Design

## Context

The MVP (`plan-equivalentes-mvp`) delivers a read-only Mon–Fri plan (5 meals/day) with a shopping list scaled by `personas`. Key current facts (see proposal for motivation):
- `domain/Calculations.kt` hardcodes the week as `(1..5).map { calcDay(it, slots) }` and `MEAL_ORDER` is already the 5 meals.
- `data/seed.json` holds 5 days × 5 meals × 9 groups = 225 slots (dayIndex 1–5). `SeedImporter` seeds the plan only when empty and refreshes catalog by version without touching plan/settings/checks.
- Week UI (`WeekScreen`) renders `calcWeek` results and labels days 1–5; `ShoppingScreen` defaults to `setOf(1,2,3,4,5)` and shows 5 chips. `SettingsRepository` (DataStore) stores `personas` and `catalog_version`.
- SMAE fidelity: quantity = portions * item.portion_amount; macros = portions * group base; equivalent-only slots (null food) are valid.

## Goals / Non-Goals

**Goals:**
- Represent a 7-day (Mon–Sun) plan using the same slot/meal structure.
- Persist a per-day "included" flag (default true for all 7) and surface it in the week view.
- Make shopping-list default day selection follow included days, while keeping manual selection.
- Keep the app offline, read-only for plan content, and SMAE-accurate.

**Non-Goals:**
- Editing meal contents/portions or creating real weekend menus (Sat/Sun are seeded empty; editing is a separate future change).
- Changing catalog, macro/quantity formulas, or personas semantics.
- Backend/sync.

## Decisions

- **Day indexing:** keep 1=Lunes .. 5=Viernes and extend to 6=Sábado, 7=Domingo. Rationale: minimal churn, matches existing data. (Alt: 0-based/enum — rejected as unnecessary migration.)
- **Weekend seed content:** for Sat/Sun seed the full 5-meals×9-groups slot grid with `foodItemId = null` and `portions = 0.0` (totals 0). Rationale: preserves the invariant "every day has the same structure", renders cleanly with existing equivalent-only handling, and requires no schema change. (Alt: no rows for weekend — rejected because code assumes day structure; alt: copy a weekday — rejected per product decision: A/vacíos.)
- **Seeding 7 days into existing installs:** `SeedImporter` currently seeds plan only when empty, so existing users would miss days 6–7. Add a small, idempotent "ensure days 6–7 exist" step: if slots for dayIndex 6/7 are absent, insert the empty Sat/Sun grid (without wiping existing plan). Runs on launch like current seed; does not touch catalog/personas/checks/inclusion.
- **Per-day inclusion persistence:** store as a `Set<Int>` of included day indexes in DataStore (single preference, default `{1,2,3,4,5,6,7}`). Rationale: matches existing DataStore settings pattern (`personas`), no Room migration. (Alt: Room table — overkill for 7 booleans.)
- **Week view:** render 7 cards (Mon–Sun) with a checkbox/tri-state indicator for "included". Non-included days remain tappable and show details but are visually de-emphasized (reduced alpha / label). Day names come from string resources (`day_6` Sábado, `day_7` Domingo).
- **Shopping default selection:** `ShoppingScreen` initializes selected days from the included-days setting (default all 7) instead of the hardcoded 1–5 set. Manual toggles remain session-local (as today) and can diverge from inclusion. (Alt: bind shopping selection permanently to inclusion — rejected; shopping selection is an ad-hoc filter.)
- **`calcWeek`:** change to `(1..7).map { calcDay(it, slots) }` (or derive from known day range). Pure function; covered by unit tests.

## Risks / Trade-offs

- [Existing installs missing Sat/Sun rows] → idempotent insert of empty day-6/7 slots on startup; never deletes/rewrites existing slots.
- [Shopping default changes from 5 to 7 days] → intentional and matches "all included by default"; users can deselect. Confirmed by product decision.
- [Empty weekend is low-value until editing exists] → accepted (explicit non-goal); days are visible and selectable so the structure is ready.
- [DataStore default when key absent] → default to all-included, which is also the correct value for fresh and upgraded installs.

## Migration Plan

- Ship updated seed.json (or generation) including Sat/Sun empty slots; bump no schema version (no Room migration needed).
- On app start: existing seeding runs; then ensure day 6/7 slots exist (insert-if-missing). Inclusion key absent => default all-included.
- Rollback: reinstall/previous build; plan rows added for 6/7 are harmless empty slots.

## Open Questions

- (none — content = empty structure, default = all included, both confirmed.)
