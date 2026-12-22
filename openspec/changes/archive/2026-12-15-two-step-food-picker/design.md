# Design

## Context

See proposal.md for motivation. Current state: `FoodPickerDialog` in `DayScreen.kt` is a single `AlertDialog` listing every food of the slot's group, each row with a decimal amount `OutlinedTextField` seeded from current assignments; header shows "Asignado: X de Y porciones" and Save is enabled only when all amounts parse ≥ 0 and sum ≤ template portions. Saving calls the existing guarded `setSlotAllocations` (validates group/cap again in the repository). Finding e.g. manzana requires scrolling past many irrelevant amount fields. This change is UX-only on top of `split-slot-food-portions` (complete, pending sync/archive — sync that change first).

## Goals / Non-Goals

**Goals:**
- Two-step dialog: (1) searchable checklist selection of group foods, preselecting current assignments; (2) decimal amounts only for selected foods, reusing the current summary/validation and Save path.
- Preserve selection and typed amounts when navigating between steps within one dialog session; Cancel/dismiss writes nothing.
- Keep the clear-all path: deselecting every previously assigned food can be saved as an empty (fully equivalent) assignment.
- Keep disabled-slot blocking, enabled-at-0 behavior, and all allocation/domain/shopping rules unchanged.

**Non-Goals:**
- Separate screens/navigation destinations for the steps (one dialog, two internal states).
- Steppers, drag-to-distribute, quick-add chips, or search persisted across dialog sessions.
- Any change to storage, repository validation, calculations, or specs of allocations.

## Decisions

- **Internal step state in the existing dialog:** `FoodPickerDialog` gains a `step` state (`Select`/`Distribute`, `remember(slot.id)`) while `options`, `amounts`, `selectedIds`, and `searchQuery` are hoisted in the same composable so Back/Continue round-trips preserve them. Step 1 title area shows the search field plus checklist rows (Checkbox + name + standard portion/unit); its confirm button becomes "Continuar" and dismiss stays "Cancelar". Step 2 shows amount rows only for `selectedIds` (in catalog order), the existing summary/validation, "Guardar" as confirm, "Atrás" as dismiss-button replacement, and Cancel remains available via dialog dismiss (system back/outside tap) discarding session state. (Alt rejected: progressive disclosure on one screen — checkbox reveals its amount field inline — because the user explicitly asked to select first and distribute afterwards, and the long catalog with fields is exactly the current pain.)
- **Selection and clearing semantics:** `selectedIds` initializes from the slot's current allocation food ids (even a 0-amount migrated row counts as assigned). "Continuar" is enabled when `selectedIds` is non-empty **or** the slot had existing assignments (all deselected = explicit clear intent); step 2 with an empty selection shows the summary (0 assigned) with Guardar saving an empty assignment. Selections made in step 1 do not write anything until Guardar in step 2 (repository call unchanged).
- **Search matching as a pure helper:** add a domain-level `foodMatchesSearch(foodName, query)` in `Calculations.kt` (next to `formatAmount`) doing trimmed, case- and accent-insensitive substring matching (NFD-normalize, strip diacritics, lowercase both sides; blank query matches all). Unit-tested in `CalculationsTest` ("datil"→"dátil seco", case folding, non-match). Step 1 list = `options.filter { foodMatchesSearch(it.name, query) }`; query state lives with the dialog (cleared when the dialog closes/reopens for another slot).
- **Amounts seeded once per dialog:** `amounts` keeps initializing from stored assigned amounts (`formatAmount(assignedPortions)`); newly selected foods default to "0" at entry time; deselecting/reselecting within the session retains typed text (map is not pruned on toggle). Step 2 entries are built **only from selected ids present in options**, preserving current parse/blank-as-0, ≥0, and sum ≤ cap + epsilon validation and the existing summary string.
- **Strings/a11y:** new resources for the search hint, Continue and Back labels (Guardar/Cancelar/Porciones/summary already exist); checkboxes carry the food name + standard portion text as before; amount fields keep decimal keyboard and portions label.

## Risks / Trade-offs

- [Two-step flow hides amounts until Continue] → Mitigation: preselection + Back preserving session state; the common case (adjust current foods) is one Continue tap away, and clear-all remains reachable via deselect-all.
- [Search normalization edge cases (ñ, ü, mixed case)] → Mitigation: NFD diacritic stripping handles the SMAE Spanish names; covered by unit tests including "dátil".
- [State leakage between slots/dialogs] → Mitigation: all picker state keyed by `remember(slot.id)` / group, initialized per open; Cancel creates no repository write, and reopening re-seeds from stored allocations.
- [Dialog height with keyboard in step 2] → Existing behavior (420.dp capped list); step 1 has no text fields except search, so keyboard overlap is limited to when search is focused.

## Migration Plan

- No data migration: dialog-local state only; stored allocations are read at open and written only on Guardar through the existing path. Rollback is a code revert; saved allocations remain valid either way.

## Open Questions

- (none — two-step flow, text search, and decimal amounts confirmed with the user; deselect-all clear path carried over from the current picker.)
