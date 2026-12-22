# Design

## Context

See `proposal.md` for motivation. Current state:

- `WeekScreen` exposes the template through an `IconButton` with the Edit icon in the `TopAppBar`, wired to `onEditTemplate`; `MainActivity` routes that callback to `Dest.Template`. The `edit_template` string is used only there, and `MainActivity` has an unused Edit icon import.
- `TemplateScreen` groups slots into template rows by meal (`MEAL_ORDER`) and then by food group, taking the first slot of each group. `PortionRow` holds its text locally and calls `onPortionChange` only on `ImeAction.Done`, so changes are persisted on field completion, not on every keystroke. Disabled groups are stored with portions 0 by the ViewModel/repository.
- `DayScreen` already exposes reusable `DayTotalsCard` and `MacroRow` composables that render a `Macro` with the app's standard labels and `formatAmount`.
- The preview must represent one day of the plan and must respond before a value is committed to the database.

## Goals / Non-Goals

**Goals:**

- Make template access discoverable from the weekly plan with a labeled action.
- Keep a one-day kcal/protein/lipids/carbohydrates summary permanently visible on the template screen.
- Derive the summary from the values currently shown in the portion fields, including uncommitted but valid input.
- Keep the calculation pure and unit-testable using the existing SMAE per-portion group equivalents.

**Non-Goals:**

- Change database schema, seed data, persistence timing, or food-allocation trimming.
- Scale the preview by people, by included days, or by all seven days.
- Add per-meal breakdowns, new navigation destinations, or new dependencies.
- Change input filtering or validation behavior of portion fields.

## Decisions

### 1. Labeled button replaces the pencil icon

Replace the `TopAppBar` `IconButton` in `WeekScreen` with a button whose label comes from a new `update_plan` string ("Actualizar plan"), keeping the existing `onEditTemplate` callback and navigation route. Remove the now-unused Edit icon import and `edit_template` string.

**Alternative:** keep the pencil and add a labeled button alongside it. Rejected: the user chose to replace it, and two entry points for the same action are redundant.

### 2. Non-scrolling totals panel above the template list

Place a totals card in the `Scaffold` content column above the `LazyColumn`, inside the scaffold padding, so it stays on screen while the meal cards scroll. Reuse `DayTotalsCard` (label "Total del día") and `MacroRow` for consistent wording, units, and formatting.

**Alternative:** render the card as the first `LazyColumn` item. Rejected: it scrolls out of view, conflicting with the requirement that totals stay visible.

### 3. Transient draft overrides for live preview

`TemplateScreen` keeps a `remember`ed mutable map of draft portions keyed by `(meal, groupId)`. `PortionRow` reports the parsed value on each valid `onValueChange` and keeps the last valid draft when input is empty or invalid; on `ImeAction.Done` it commits through the existing `onPortionChange` callback and removes the draft. The displayed totals are computed from stored slot portions with drafts overlaid.

Drafts are UI-only state: leaving the screen discards them, and a draft is dropped when its stored value changes (for example after committing or disabling a group). Disabled groups always contribute zero regardless of any draft.

**Alternative:** write to the repository on every keystroke. Rejected: frequent database writes and allocation trimming would make intermediate values persistent.

**Alternative:** lift all text state into the parent. Rejected: larger refactor of a recently fixed input field with cursor-handling risk.

### 4. Pure domain helper for one-day totals

Add `calcTemplateDailyMacros(slots, overrides, disabledGroups)` to `Calculations.kt`. It reduces the slots to one representative per `(meal, groupId)`, uses the override when present (otherwise the stored portions), treats disabled groups as zero, and sums `portions * groupMacroBase` into a `Macro` using the same equivalent base as `slotMacros`. The UI converts the existing `SettingsRepository.templateGroupKey` strings into `(meal, groupId)` pairs for overrides and disabled groups; the key format is unchanged.

**Alternative:** clone one day's slots and call `calcDay(1, ...)`. Rejected: couples the template preview to a specific day's rows and needs synthetic slot copies.

### 5. Verification strategy

Cover the helper in `CalculationsTest.kt` for: one-day (not seven-day) totals, multiple groups and meals, overrides, disabled groups, zero portions, and independence from people/day-selection settings. Verify the UI by `./gradlew test`, `./gradlew assembleDebug`, and a device check of the button and live panel behavior.

## Risks / Trade-offs

- **Risk:** a draft value is visible but not persisted if the app is closed before the field is completed → **Mitigation:** the preview is explicitly transient; persisted behavior and the commit-on-Done model are unchanged, and reopening shows saved totals.
- **Risk:** stored value changes while a draft exists (disable, catalog refresh, another screen edit) → **Mitigation:** drafts are keyed and cleared when the corresponding stored value changes; disabled groups take precedence and contribute zero.
- **Risk:** invalid or empty input could make totals blank or misleading → **Mitigation:** keep the last valid draft and retain the existing field error state.
- **Risk:** group macro bases differing between days would make the representative slot ambiguous → **Mitigation:** the catalog is shared across days by design; the helper takes the first slot per meal and group explicitly and documents it.

## Migration Plan

No data migration: the change is UI plus a pure calculation helper. Rollback is a code revert with no stored state to clean up. Verify with `./gradlew test`, `./gradlew assembleDebug`, and an on-device check of the weekly-plan button and the template's live totals.

## Open Questions

None. The user chose one-day totals and replacement of the pencil icon.
