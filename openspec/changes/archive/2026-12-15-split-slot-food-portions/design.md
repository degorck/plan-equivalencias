# Design

## Context

See proposal.md for motivation. Current state:
- `meal_slot` holds one row per day × meal × group (315 rows) with a single nullable `foodItemId` and `portions` (the template value replicated across days). `SlotWithFood` joins that one food; domain `calcSlot` derives one quantity (`portions × item.portionAmount`) and macros (`portions × group base`); `aggregateShopping` sums that one food per slot.
- The day picker is single-radio immediate-select (`FoodPickerDialog` → `setSlotFood`); the template bulk update (`setTemplatePortions`) already preserves `foodItemId`. The just-implemented `disable-template-groups` change (complete, pending sync/archive — this change builds on it) persists disabled meal + group rows in DataStore, locks their template field at 0, blocks day picking, and preserves the single selected food inactive.
- Room DB is version 1 (`fallbackToDestructiveMigration()`, schema 1.json exported under `app/schemas/...AppDatabase/`). Any v2 must ship a real `Migration(1, 2)` — a destructive upgrade would wipe the user's plan, edited portions, and food choices.

## Goals / Non-Goals

**Goals:**
- Let a day slot's template portions be split across multiple concrete foods of the same group (decimal assignments, sum ≤ template portions, remainder = unnamed equivalent), saved per day.
- Show one quantity row per assigned food plus a remainder row when needed; keep slot/meal/day macro totals based on total template portions.
- Aggregate shopping quantities per assigned food (effective assignments only); remainder excluded.
- Persist allocations locally across restart, catalog refresh, and app upgrade (migrate existing single-food selections losslessly).
- Implement confirmed trimming (option B): lowering template portions trims allocations newest-first until they fit; the disabled flow preserves allocations untrimmed (inactive at effective 0).

**Non-Goals:**
- Per-day portion overrides (template remains the only source of slot totals; allocations subdivide it).
- Changing SMAE formulas, the catalog, seed data, or shopping check-off/share behavior.
- Auto-scaling allocations proportionally (explicitly not option A) or blocking template reductions (not option C).

## Decisions

- **New allocation table; slot keeps the template total:** add `slot_food_allocation(id AUTOINCREMENT, slotId, foodItemId, portions, updatedAt)` with a unique `(slotId, foodItemId)` index. `meal_slot.portions` stays the template total for the slot; `meal_slot.foodItemId` stops being written/read as the source of truth (column kept to avoid a table rebuild). Rationale: allocations are plan data next to slots, queried/joined with food info, and updated transactionally with template changes. (Alt rejected: splitting `meal_slot` into multiple rows per food — template bulk updates, slot identity, and remainder handling all become ambiguous. Alt rejected: DataStore/JSON allocations — core plan data outside Room transaction with template updates, hard to query/test.)
- **Migration 1→2 creates allocations from current selections:** `MIGRATION_1_2` creates the table/indexes and inserts one allocation per slot with non-null `foodItemId`, amount = that slot's current `portions` (template-replicated, so it exactly fits the cap; `updatedAt = 0` for migrated rows). DB version bumps to 2 (schema 2.json exported); the destructive fallback stays only for downgrades/other missing paths. First-seed path: `SeedImporter` inserts allocation rows for named seed slots (amount = seed slot portions, including 0-amount rows preserving seeded identity) alongside the slots it already inserts; weekend backfill slots are foodless. (Alt rejected: deriving allocations at runtime from legacy `foodItemId` forever — dual source of truth.)
- **Effective allocations are a pure domain concept:** calculations receive slot + its allocation rows (+ disabled flag) and compute *effective* portions per allocation: 0 for every allocation while the group is disabled; otherwise the stored amounts, virtually trimmed newest-first (`updatedAt` DESC, then `id` DESC) if their sum exceeds the slot's template portions (possible transiently after re-enabling a group whose preserved allocations sum above the current 0/low cap, before any save). Remainder = slot portions − Σ effective (≥ 0). Allocation quantity = effective × item standard portion; allocation macros = effective × group base; slot macros remain slot-portions × group base, so allocation rows + remainder row always sum to the slot total. (Alt rejected: mutating stored allocations on re-enable — would destroy the preserved amounts the disabled flow promises to keep.)
- **Template lowering trims persistently, newest-first (option B):** enabled `setTemplatePortions` runs in one Room transaction: update slot portions for the meal + group, then per affected slot reduce allocations newest-first (partial reduction of the marginal allocation; allocations reaching 0 are deleted) until Σ ≤ new portions. The disable path calls the same slot update with trimming explicitly skipped (portions → 0, allocations untouched), preserving the `disable-template-groups` semantics. Trimming triggers on every enabled portion set (including typing through intermediate values and manual 0 — manual 0 therefore removes allocation amounts, unlike the disabled off state).
- **Picker becomes amount entry with Save/Cancel:** replace radios with one row per group food (name + standard portion/unit + decimal amount field seeded from current stored assignments, "0" if none), a header showing assigned-total vs template cap, and Save enabled only when every amount parses ≥ 0 and the sum ≤ cap (epsilon-tolerant). Save replaces the slot's allocations atomically (amounts > 0 only; all-zero clears to fully-equivalent). No amounts-row/equivalent toggle row remains — amount 0 means unassigned. VM/repository re-validate (foods belong to the slot's group, amounts ≥ 0, sum ≤ cap) before writing, mirroring the existing guard style. Stepper buttons are not required; free decimal entry matches template editing and exact caps.
- **Domain/UI expansion:** new allocation-with-food query (slot day/meal/group + item name/portion/unit + allocated portions + `updatedAt`); `MainViewModel` exposes allocations alongside slots/disabled-groups. `calcDay` gains allocation-aware expansion (per-allocation rows + remainder row when > 0, single equivalent row when there are no allocations); `calcWeek` totals are unchanged (slot macros). `aggregateShopping` sums effective allocation quantities per food + unit over selected days × personas (zero-effective allocations behave as today's zero-quantity named slots); remainder never included.

## Risks / Trade-offs

- [Room v1→v2 upgrade must not lose plan data] → Mitigation: explicit `Migration(1, 2)` (create + backfill allocations only; no slot rows altered except ceasing to use `foodItemId`), schema export, and a migration test building a v1 DB with a named-food slot and asserting the migrated allocation.
- [Transient allocations-sum > cap after re-enable] → Mitigation: effective-allocation trimming in calculations (display/shopping never exceed the cap) and persistent trimming on the next enabled template portion save or picker save.
- [Trimming is destructive (newest allocations lost when template is lowered)] → Accepted by product decision (option B); newest-first is deterministic (updatedAt, then id) and test-covered.
- [Picker with a decimal field per food is heavier than radios] → Mitigation: validated Save state (sum vs cap shown), amounts default to current assignments, and repository-side validation as backstop.
- [Sequencing with `disable-template-groups`] → This change's deltas assume that change is synced first (its disabled requirements/scenarios are carried into the modified blocks here); archive/sync in that order.

## Migration Plan

- Ship DB v2 with `MIGRATION_1_2`: upgrade preserves slots/portions/settings/checks and backfills allocations; fresh installs seed slots + allocations together. No DataStore changes (disabled groups key untouched).
- Rollback: previous builds cannot read v2 (Room would fall back destructively on downgrade) — rollback effectively means reinstalling/re-seeding; acceptable for this local-only app, and the reason the forward migration must be lossless.

## Open Questions

- (none — mechanism, trimming rule (B), remainder-as-equivalent, one-row-per-allocation display, single-selection migration, and shopping aggregation were confirmed with the user.)
