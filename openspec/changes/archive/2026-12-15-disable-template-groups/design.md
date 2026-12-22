# Design

## Context

See proposal.md for motivation. Current state:
- Template portions live in existing `meal_slot.portions` rows (7 days × 5 meals × 9 groups). `PlanRepository.setTemplatePortions(meal, groupId, portions)` bulk-updates portions for a meal + group across all days and already preserves each day's `foodItemId`. `TemplateScreen` renders each meal + group row with an editable decimal field (min 0).
- `DayScreen` makes every slot row clickable and opens `FoodPickerDialog` regardless of portions; `MainViewModel.setSlotFood` writes the per-day `foodItemId`.
- Local settings already persist a comparable set-valued preference (`includedDays`, `Set<Int>` as strings) in DataStore via `SettingsRepository` (default applied when the key is absent).
- Room DB is version 1 with `fallbackToDestructiveMigration()` — a schema version bump without a proper migration would wipe the user's plan. This change must not rely on a destructive migration.

## Goals / Non-Goals

**Goals:**
- Add a persisted per-(meal, group) disabled/off state: checked checkbox in the template locks portions at 0 on all days and disables the portion field; unchecking re-enables editing at 0 without restoring the prior value.
- Preserve per-day food selections while disabled (inactive at portion 0) and make them usable again after re-enable + portions > 0.
- Block food selection/changing for disabled slots in the day view (row still visible at 0).
- Keep "enabled with portion 0" distinct from "disabled": enabled-at-0 stays editable and selectable.

**Non-Goals:**
- Clearing per-day foods on disable, or restoring the pre-disable portion on re-enable (both explicitly excluded by the user).
- A single global per-group toggle across all meals (the toggle is per template row: meal + group).
- Changing SMAE calculations, shopping aggregation, seed/importer behavior, or the Room schema.

## Decisions

- **Persist disabled state in DataStore, not Room:** add a `stringSetPreferencesKey` (e.g. `disabled_template_groups`) in `SettingsRepository` holding encoded `"<meal>|<groupId>"` entries (default: empty set = nothing disabled), with a `setTemplateGroupDisabled(meal, groupId, disabled)` updater mirroring `setDayIncluded`, exposed through `MainViewModel` as a `StateFlow<Set<String>>`. Rationale: same established pattern as `includedDays`, no Room schema change (avoids the destructive-fallback migration risk above), survives restart, and is untouched by catalog refresh (importer only writes the catalog-version key). (Alt rejected: new Room entity/column for disabled — needs migration off a destructive-fallback v1 DB, risking plan loss for no benefit. Alt rejected: deriving "disabled" from `portions == 0` — conflates enabled-at-0, which must stay editable/selectable.)
- **Turn-off reuses the existing bulk portion update:** disabling a meal + group calls `setTemplatePortions(meal, groupId, 0.0)` first (portions → 0 on every day, `foodItemId` preserved by construction) and only then persists the disabled flag. Order matters across the two stores: if the process dies in between, the safe intermediate state is "enabled at 0", never "locked with stale non-zero portions". Re-enabling only clears the flag; portions are already 0 and stay editable from there (no stored prior value to restore).
- **Enforce the invariant at the ViewModel as well as the UI:** `MainViewModel.setTemplatePortions` ignores calls for a disabled meal + group and `setSlotFood` ignores calls for a disabled slot, in addition to the disabled text field / non-clickable day row. Rationale: defense-in-depth against stale UI state; the UI is the primary affordance, the ViewModel guards the rule.
- **Template UI:** each `PortionRow` gains a `Checkbox` with an adjacent "Apagado" label (checked = off, per the confirmed semantics — the label makes the inverted checked meaning explicit) wired to the disabled toggle, and the portion `OutlinedTextField` gets `enabled = !disabled`.
- **Day UI:** `DayScreen` receives the disabled set; a disabled slot row renders de-emphasized (reduced alpha), is not clickable (picker never opens), and otherwise renders as today (preserved food name/placeholder, 0 portions, zero quantity/macros — existing 0-portion calculation). No dialog changes needed for enabled slots.

## Risks / Trade-offs

- [Cross-store write is not atomic (Room portions + DataStore flag)] → Mitigation: portions-first ordering above leaves only the safe enabled-at-0 intermediate; both writes are local and fast, sequenced in one ViewModel coroutine.
- [Checked-means-off checkbox could confuse] → Mitigation: adjacent "Apagado" label next to the checkbox so the checked state reads as "this group is off".
- [Preserved food name still shown while disabled] → Mitigation: row is de-emphasized and non-interactive; the name communicates what will return on re-enable, and quantity/macros are 0.
- [User disables a group, then expects the old portion back on re-enable] → Accepted by product decision (confirmed): re-enable starts at 0.

## Migration Plan

- No Room/DataStore migration: a new DataStore key with an empty-set default means existing installs start with every group enabled and current portions/foods untouched; first launch rewrites nothing.
- Rollback: a previous build simply ignores the new settings key; portions already set to 0 remain 0 and preserved per-day foods are still in place.

## Open Questions

- (none — semantics confirmed with the user: per meal + group row, checked = off locked at 0, uncheck re-enables at 0 without restoring, per-day foods preserved, day row visible-but-inert while off.)
