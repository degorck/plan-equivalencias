# Tasks

## 1. Search matching helper

- [x] 1.1 Add a pure `foodMatchesSearch(foodName, query)` helper in `Calculations.kt` (trimmed, case- and accent-insensitive substring match; blank query matches everything) and verify with unit tests in `CalculationsTest` covering "datil" matching "dátil seco", case folding, blank query, and non-matching text.

## 2. Two-step picker UI

- [x] 2.1 Refactor `FoodPickerDialog` into an internal two-step state machine hoisting selection/search/amounts state in the dialog: Step 1 shows a search field plus checkbox checklist of the slot group's foods (preselecting currently assigned foods, list filtered by `foodMatchesSearch`) with "Continuar" enabled when at least one food is selected or existing assignments are being cleared; verify `./gradlew assembleDebug` succeeds and on device/emulator that opening the picker preselects current foods, searching (e.g. "manz") filters the list, and Continue gating behaves as specified.

- [x] 2.2 Implement Step 2 (distribute): amount fields only for selected foods seeded from current assignments (new selections default 0), the existing assigned-vs-cap summary and Save validation (parse ≥ 0, sum ≤ template portions), "Guardar" replacing assignments through the existing guarded save (empty selection saves a fully equivalent slot), "Atrás" returning to Step 1 preserving selection, typed amounts, and search text, and Cancel/dismiss discarding everything; verify on device/emulator that searching/selecting two foods then distributing amounts saves the split day rows, over-cap amounts block Guardar, Back preserves typed amounts, Cancel leaves stored assignments unchanged, and deselect-all saves an empty assignment.

## 3. Verification

- [x] 3.1 Run `./gradlew test` and `./gradlew assembleDebug` (both succeed), install on device/emulator, and verify end-to-end: the two-step flow saves a split assignment visible in day rows and the shopping list, assignments persist across restart, an enabled-at-0 slot cannot save positive amounts, and disabled template groups still block the picker entirely.
